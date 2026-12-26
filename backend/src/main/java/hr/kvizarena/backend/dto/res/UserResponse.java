package hr.kvizarena.backend.dto.res;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        int elo
) {
}
