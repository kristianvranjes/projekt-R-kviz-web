package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.res.UserResponse;
import hr.kvizarena.backend.entity.UserEntity;
import hr.kvizarena.backend.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Dohvat korisnika za prikaz u odgovorima. */
@Component
@RequiredArgsConstructor
public class Users {

    private final UserJpaRepository users;

    public Map<UUID, UserResponse> byIds(Collection<UUID> ids) {
        Map<UUID, UserResponse> map = new HashMap<>();
        for (UserEntity u : users.findAllById(ids.stream().filter(Objects::nonNull).distinct().toList())) {
            map.put(u.getId(), AuthService.toResponse(u));
        }
        return map;
    }
}
