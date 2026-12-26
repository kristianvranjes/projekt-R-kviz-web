package hr.kvizarena.backend.dto.res;

import hr.kvizarena.backend.entity.DuelStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Stanje dvoboja. Bodovi igrača vide se tek kad je dvoboj gotov.
 * myRole: CHALLENGER, OPPONENT ili NONE.
 */
public record DuelResponse(
        UUID id,
        String code,
        UUID quizId,
        String quizTitle,
        int questionCount,
        DuelStatus status,
        UserResponse challenger,
        UserResponse opponent,
        String myRole,
        UUID myAttemptId,
        boolean challengerFinished,
        boolean opponentFinished,
        Integer challengerScore,
        Integer opponentScore,
        Long challengerDurationSeconds,
        Long opponentDurationSeconds,
        UUID winnerId,
        boolean draw,
        Integer challengerEloChange,
        Integer opponentEloChange,
        Instant deadline,
        Instant createdAt,
        Instant completedAt,
        UUID tournamentId,
        Integer round
) {
}
