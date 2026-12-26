package hr.kvizarena.backend.dto.res;

import hr.kvizarena.backend.entity.DuelStatus;

import java.time.Instant;
import java.util.UUID;

public record TournamentMatchResponse(
        int round,
        int position,
        String duelCode,
        DuelStatus status,
        UserResponse player1,
        UserResponse player2,
        UUID winnerId,
        Instant deadline
) {
}
