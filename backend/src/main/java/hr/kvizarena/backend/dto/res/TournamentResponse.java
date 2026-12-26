package hr.kvizarena.backend.dto.res;

import hr.kvizarena.backend.entity.TournamentStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TournamentResponse(
        UUID id,
        String code,
        String name,
        UUID quizId,
        String quizTitle,
        int size,
        int roundHours,
        TournamentStatus status,
        UserResponse organizer,
        List<UserResponse> players,
        int rounds,
        List<TournamentMatchResponse> matches,
        UserResponse winner,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt
) {
}
