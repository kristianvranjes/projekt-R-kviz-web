package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.LoginRequest;
import hr.kvizarena.backend.dto.req.RegisterRequest;
import hr.kvizarena.backend.dto.res.AuthResponse;
import hr.kvizarena.backend.dto.res.UserResponse;
import hr.kvizarena.backend.entity.SessionEntity;
import hr.kvizarena.backend.entity.UserEntity;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.UnauthorizedException;
import hr.kvizarena.backend.repository.SessionJpaRepository;
import hr.kvizarena.backend.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();
    // za usporedbu kad korisnik ne postoji, da odgovor traje jednako dugo
    private static final String DUMMY_HASH = ENCODER.encode("nepostojeci-korisnik");

    private final UserJpaRepository users;
    private final SessionJpaRepository sessions;

    @Value("${kvizarena.auth.trajanje-sesije-dana:30}")
    private int sessionDays;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String username = req.username().trim();
        if (users.findByUsername(username).isPresent())
            throw new ConflictException("Korisničko ime je zauzeto.");

        UserEntity u = new UserEntity();
        u.setId(UUID.randomUUID());
        u.setUsername(username);
        u.setName(username);
        u.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim().toLowerCase());
        u.setPasswordHash(ENCODER.encode(req.password()));
        u.setElo(1000);
        u.setCreatedAt(Instant.now());
        users.saveAndFlush(u);
        return newSession(u);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        Optional<UserEntity> found = users.findByUsername(req.username().trim());
        String hash = found.map(UserEntity::getPasswordHash).orElse(null);
        boolean ok = ENCODER.matches(req.password(), hash != null ? hash : DUMMY_HASH) && hash != null;
        if (!ok) throw new UnauthorizedException("Pogrešno korisničko ime ili lozinka.");
        return newSession(found.get());
    }

    @Transactional
    public void logout(String token) {
        if (token != null && !token.isBlank()) sessions.deleteById(hash(token));
    }

    @Transactional(readOnly = true)
    public Optional<UUID> userIdForToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return sessions.findById(hash(token))
                .filter(s -> s.getExpiresAt().isAfter(Instant.now()))
                .map(SessionEntity::getUserId);
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        if (userId == null) throw new UnauthorizedException("Prijava je obavezna.");
        return users.findById(userId).map(AuthService::toResponse)
                .orElseThrow(() -> new UnauthorizedException("Prijava je obavezna."));
    }

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void deleteExpiredSessions() {
        sessions.deleteExpired(Instant.now());
    }

    private AuthResponse newSession(UserEntity u) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();

        SessionEntity s = new SessionEntity();
        s.setTokenHash(hash(token));
        s.setUserId(u.getId());
        s.setCreatedAt(now);
        s.setExpiresAt(now.plus(Duration.ofDays(sessionDays)));
        sessions.save(s);
        return new AuthResponse(token, s.getExpiresAt(), toResponse(u));
    }

    public static UserResponse toResponse(UserEntity u) {
        return new UserResponse(u.getId(), u.displayName(), u.getElo());
    }

    static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
