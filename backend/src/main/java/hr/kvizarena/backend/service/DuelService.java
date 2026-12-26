package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.CreateDuelRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.DuelResponse;
import hr.kvizarena.backend.dto.res.HeadToHeadResponse;
import hr.kvizarena.backend.dto.res.LeaderboardEntryResponse;
import hr.kvizarena.backend.dto.res.UserResponse;
import hr.kvizarena.backend.entity.DuelEntity;
import hr.kvizarena.backend.entity.DuelStatus;
import hr.kvizarena.backend.entity.UserEntity;
import hr.kvizarena.backend.exception.BadRequestException;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.ForbiddenException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.model.AttemptStatus;
import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.model.QuizAttempt;
import hr.kvizarena.backend.model.QuizResult;
import hr.kvizarena.backend.repository.DuelJpaRepository;
import hr.kvizarena.backend.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Asinkroni dvoboj: izazivač pošalje link, oba igrača rješavaju istu kopiju kviza
 * kad stignu, a poslužitelj nakon obje igre odredi pobjednika i promijeni ELO.
 */
@Service
@RequiredArgsConstructor
public class DuelService {

    private final DuelJpaRepository duels;
    private final UserJpaRepository users;
    private final QuizService quizService;
    private final AttemptService attemptService;
    private final QuizSnapshots snapshots;
    private final Users userLookup;
    private final ApplicationEventPublisher events;
    private final JdbcTemplate jdbc;
    private final PlatformTransactionManager txManager;

    @Value("${kvizarena.dvoboj.rok-sati:72}")
    private int deadlineHours;

    @Transactional
    public DuelResponse create(UUID userId, CreateDuelRequest req) {
        Quiz quiz = quizService.getQuizToPlay(req.quizId(), userId);
        if (quiz.getQuestions().isEmpty()) throw new BadRequestException("Kviz nema pitanja.");

        UUID opponentId = null;
        if (req.opponent() != null && !req.opponent().isBlank()) {
            opponentId = users.findByUsername(req.opponent().trim())
                    .map(UserEntity::getId)
                    .orElseThrow(() -> new NotFoundException("Korisnik nije pronađen: " + req.opponent().trim()));
            if (opponentId.equals(userId)) throw new BadRequestException("Ne možete izazvati sami sebe.");
        }

        Instant now = Instant.now();
        DuelEntity d = new DuelEntity();
        d.setId(UUID.randomUUID());
        d.setCode(Codes.unique(duels::existsByCode));
        d.setQuizId(quiz.getId());
        d.setQuizTitle(quiz.getTitle());
        d.setContent(snapshots.toJson(quiz));
        d.setStatus(DuelStatus.OPEN);
        d.setChallengerId(userId);
        d.setOpponentId(opponentId);
        d.setDeadline(now.plus(Duration.ofHours(deadlineHours)));
        d.setCreatedAt(now);
        duels.save(d);
        return view(d, userId);
    }

    @Transactional
    public DuelResponse get(String code, UUID userId) {
        DuelEntity d = duels.findByCode(code).orElseThrow(() -> new NotFoundException("Dvoboj nije pronađen."));
        d = processIfOverdue(d.getId());
        return view(d, userId);
    }

    @Transactional
    public DuelResponse accept(String code, UUID userId) {
        DuelEntity d = lockByCode(code);
        accept(d, userId);
        return view(d, userId);
    }

    /** Pokreće (ili nastavlja) igračev pokušaj u dvoboju; dalje se igra preko /api/attempts. */
    @Transactional
    public AttemptResponse play(String code, UUID userId) {
        DuelEntity d = lockByCode(code);
        boolean opponentNotAccepted = !userId.equals(d.getChallengerId())
                && (d.getStatus() == DuelStatus.OPEN || !d.isParticipant(userId));
        if (opponentNotAccepted) accept(d, userId);

        boolean challenger = userId.equals(d.getChallengerId());
        UUID attemptId = challenger ? d.getChallengerAttemptId() : d.getOpponentAttemptId();
        if (attemptId == null) {
            if (d.getStatus() != DuelStatus.OPEN && d.getStatus() != DuelStatus.ACCEPTED)
                throw new ConflictException("Dvoboj je završen.");
            if (Instant.now().isAfter(d.getDeadline()))
                throw new ConflictException("Rok za dvoboj je istekao.");
            QuizAttempt a = attemptService.create(snapshots.fromJson(d.getContent()), userId);
            attemptId = a.getId();
            if (challenger) d.setChallengerAttemptId(attemptId);
            else d.setOpponentAttemptId(attemptId);
            duels.save(d);
        }
        return attemptService.getAttempt(attemptId, userId);
    }

    @Transactional(readOnly = true)
    public List<DuelResponse> mine(UUID userId) {
        return duels.findByUser(userId).stream().map(d -> view(d, userId)).toList();
    }

    @Transactional(readOnly = true)
    public HeadToHeadResponse headToHead(UUID userId, String otherUsername) {
        UserEntity other = users.findByUsername(otherUsername.trim())
                .orElseThrow(() -> new NotFoundException("Korisnik nije pronađen: " + otherUsername.trim()));
        if (other.getId().equals(userId)) throw new BadRequestException("Odaberite drugog korisnika.");
        UserEntity me = users.findById(userId).orElseThrow(() -> new NotFoundException("Korisnik nije pronađen."));

        int wins = 0, losses = 0, draws = 0;
        List<DuelResponse> list = new ArrayList<>();
        for (DuelEntity d : duels.findHeadToHead(userId, other.getId())) {
            if (d.isDraw()) draws++;
            else if (userId.equals(d.getWinnerId())) wins++;
            else losses++;
            list.add(view(d, userId));
        }
        return new HeadToHeadResponse(AuthService.toResponse(me), AuthService.toResponse(other),
                wins, losses, draws, list);
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> leaderboard(int limit) {
        int n = Math.max(1, Math.min(limit, 200));
        List<LeaderboardEntryResponse> rows = jdbc.query("""
                select k.id, k.korisnicko_ime, k.elo,
                       count(d.id) as odigrano,
                       count(d.id) filter (where not d.nerijeseno and d.pobjednik_id = k.id) as pobjede,
                       count(d.id) filter (where d.nerijeseno) as nerijeseno
                from korisnik k
                left join dvoboj d on d.status = 'COMPLETED'
                     and (d.izazivac_id = k.id or d.protivnik_id = k.id)
                where k.korisnicko_ime is not null
                group by k.id
                order by k.elo desc, pobjede desc, lower(k.korisnicko_ime)
                limit ?""", (rs, i) -> {
            int played = rs.getInt("odigrano"), wins = rs.getInt("pobjede"), draws = rs.getInt("nerijeseno");
            return new LeaderboardEntryResponse(0, rs.getObject("id", UUID.class), rs.getString("korisnicko_ime"),
                    rs.getInt("elo"), played, wins, played - wins - draws, draws);
        }, n);

        // isti rejting = isto mjesto
        List<LeaderboardEntryResponse> ranked = new ArrayList<>();
        int rank = 0;
        for (int i = 0; i < rows.size(); i++) {
            LeaderboardEntryResponse r = rows.get(i);
            if (i == 0 || r.elo() != rows.get(i - 1).elo()) rank = i + 1;
            ranked.add(new LeaderboardEntryResponse(rank, r.userId(), r.username(), r.elo(),
                    r.played(), r.wins(), r.losses(), r.draws()));
        }
        return ranked;
    }

    @EventListener
    public void onAttemptCompleted(AttemptCompletedEvent e) {
        duels.findByAttemptId(e.attemptId())
                .flatMap(d -> duels.lockById(d.getId()))
                .ifPresent(this::finishIfBothPlayed);
    }

    /** Svake minute poništi dvoboje kojima je istekao rok. */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void processOverdue() {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        for (UUID id : duels.findOverdueIds(Instant.now())) {
            tx.executeWithoutResult(s -> processIfOverdue(id));
        }
    }

    /**
     * Ako je rok istekao: dovrši pokušaje kojima je isteklo vrijeme, a ako i dalje
     * nisu oba igrača odigrala, dvoboj se poništava (bez promjene ELO-a).
     */
    @Transactional
    public DuelEntity processIfOverdue(UUID duelId) {
        DuelEntity d = duels.lockById(duelId).orElseThrow();
        boolean active = d.getStatus() == DuelStatus.OPEN || d.getStatus() == DuelStatus.ACCEPTED;
        if (!active || d.getDeadline() == null || !Instant.now().isAfter(d.getDeadline())) return d;

        for (UUID a : new UUID[]{d.getChallengerAttemptId(), d.getOpponentAttemptId()}) {
            if (a != null) attemptService.refresh(a);
        }
        if (d.getStatus() == DuelStatus.COMPLETED) return d;
        if (inProgress(d.getChallengerAttemptId()) || inProgress(d.getOpponentAttemptId())) return d;

        d.setStatus(DuelStatus.EXPIRED);
        d.setCompletedAt(Instant.now());
        // u turniru prolazi igrač koji je odigrao (bez ELO-a); ako nitko nije, odlučuje ždrijeb
        boolean c = completed(d.getChallengerAttemptId()), o = completed(d.getOpponentAttemptId());
        if (c != o) d.setWinnerId(c ? d.getChallengerId() : d.getOpponentId());
        duels.save(d);
        events.publishEvent(new DuelDecidedEvent(d.getId()));
        return d;
    }

    private void accept(DuelEntity d, UUID userId) {
        if (d.isParticipant(userId) && d.getStatus() != DuelStatus.OPEN) return;
        if (d.getTournamentId() != null) throw new ForbiddenException("Ovo je turnirska utakmica drugih igrača.");
        if (userId.equals(d.getChallengerId())) throw new BadRequestException("Ne možete prihvatiti vlastiti izazov.");
        if (d.getStatus() != DuelStatus.OPEN) throw new ConflictException("Izazov više nije otvoren.");
        if (Instant.now().isAfter(d.getDeadline())) throw new ConflictException("Rok za dvoboj je istekao.");
        if (d.getOpponentId() != null && !d.getOpponentId().equals(userId))
            throw new ForbiddenException("Ovaj izazov je poslan drugom korisniku.");
        d.setOpponentId(userId);
        d.setStatus(DuelStatus.ACCEPTED);
        d.setAcceptedAt(Instant.now());
        duels.save(d);
    }

    private void finishIfBothPlayed(DuelEntity d) {
        if (d.getStatus() == DuelStatus.COMPLETED || d.getStatus() == DuelStatus.EXPIRED) return;
        QuizResult rc = d.getChallengerAttemptId() == null ? null : attemptService.resultOf(d.getChallengerAttemptId());
        QuizResult ro = d.getOpponentAttemptId() == null ? null : attemptService.resultOf(d.getOpponentAttemptId());
        if (rc == null || ro == null) return;

        // više bodova pobjeđuje, kod jednakih bodova brži
        int cmp = Integer.compare(rc.getScore(), ro.getScore());
        if (cmp == 0) cmp = Long.compare(ro.getDurationSeconds(), rc.getDurationSeconds());
        double scoreChallenger = cmp > 0 ? 1 : cmp < 0 ? 0 : 0.5;

        // zaključavanje uvijek istim redom, da dva dvoboja ne čekaju jedan drugog
        boolean challengerFirst = d.getChallengerId().compareTo(d.getOpponentId()) < 0;
        UserEntity first = users.lockById(challengerFirst ? d.getChallengerId() : d.getOpponentId()).orElseThrow();
        UserEntity second = users.lockById(challengerFirst ? d.getOpponentId() : d.getChallengerId()).orElseThrow();
        UserEntity c = challengerFirst ? first : second;
        UserEntity o = challengerFirst ? second : first;

        int delta = EloCalculator.change(c.getElo(), o.getElo(), scoreChallenger);
        c.setElo(c.getElo() + delta);
        o.setElo(o.getElo() - delta);
        users.save(c);
        users.save(o);

        d.setChallengerEloChange(delta);
        d.setOpponentEloChange(-delta);
        d.setDraw(cmp == 0);
        d.setWinnerId(cmp > 0 ? d.getChallengerId() : cmp < 0 ? d.getOpponentId() : null);
        d.setStatus(DuelStatus.COMPLETED);
        d.setCompletedAt(Instant.now());
        duels.save(d);
        events.publishEvent(new DuelDecidedEvent(d.getId()));
    }

    private DuelEntity lockByCode(String code) {
        UUID id = duels.findByCode(code).map(DuelEntity::getId)
                .orElseThrow(() -> new NotFoundException("Dvoboj nije pronađen."));
        processIfOverdue(id);
        return duels.lockById(id).orElseThrow();
    }

    private boolean inProgress(UUID attemptId) {
        if (attemptId == null) return false;
        QuizAttempt a = attemptService.attemptOf(attemptId);
        return a != null && a.getStatus() == AttemptStatus.IN_PROGRESS;
    }

    private boolean completed(UUID attemptId) {
        return attemptId != null && attemptService.resultOf(attemptId) != null;
    }

    DuelResponse view(DuelEntity d, UUID userId) {
        Map<UUID, UserResponse> u = userLookup.byIds(Arrays.asList(d.getChallengerId(), d.getOpponentId()));
        String role = userId == null ? "NONE"
                : userId.equals(d.getChallengerId()) ? "CHALLENGER"
                : userId.equals(d.getOpponentId()) ? "OPPONENT" : "NONE";
        UUID myAttempt = "CHALLENGER".equals(role) ? d.getChallengerAttemptId()
                : "OPPONENT".equals(role) ? d.getOpponentAttemptId() : null;

        QuizResult rc = d.getChallengerAttemptId() == null ? null : attemptService.resultOf(d.getChallengerAttemptId());
        QuizResult ro = d.getOpponentAttemptId() == null ? null : attemptService.resultOf(d.getOpponentAttemptId());
        boolean over = d.getStatus() == DuelStatus.COMPLETED || d.getStatus() == DuelStatus.EXPIRED;

        return new DuelResponse(
                d.getId(), d.getCode(), d.getQuizId(), d.getQuizTitle(),
                snapshots.fromJson(d.getContent()).getQuestions().size(),
                d.getStatus(),
                u.get(d.getChallengerId()), u.get(d.getOpponentId()),
                role, myAttempt,
                rc != null, ro != null,
                over && rc != null ? rc.getScore() : null,
                over && ro != null ? ro.getScore() : null,
                over && rc != null ? rc.getDurationSeconds() : null,
                over && ro != null ? ro.getDurationSeconds() : null,
                d.getWinnerId(), d.isDraw(),
                d.getChallengerEloChange(), d.getOpponentEloChange(),
                d.getDeadline(), d.getCreatedAt(), d.getCompletedAt(),
                d.getTournamentId(), d.getRound());
    }
}
