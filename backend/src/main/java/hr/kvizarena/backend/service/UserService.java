package hr.kvizarena.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final JdbcTemplate jdbc;

    public void ensureExists(UUID userId) {
        jdbc.update("insert into korisnik (id, ime) values (?, 'Gost') on conflict (id) do nothing", userId);
    }
}