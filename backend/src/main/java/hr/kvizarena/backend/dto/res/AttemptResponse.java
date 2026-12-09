package hr.kvizarena.backend.dto.res;

import hr.kvizarena.backend.model.AttemptStatus;

import java.time.Instant;
import java.util.UUID;

public record AttemptResponse(
        UUID attemptId,
        UUID quizId,
        AttemptStatus status,
        int currentQnIdx,
        int totalQuestions,
        Instant startedAt,
        Instant questionDeadline,
        Instant serverTime,
        QuestionResponse currentQuestion
) {
}
