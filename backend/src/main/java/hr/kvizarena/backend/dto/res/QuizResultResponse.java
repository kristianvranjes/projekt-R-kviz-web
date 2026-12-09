package hr.kvizarena.backend.dto.res;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record QuizResultResponse(
        UUID attemptId,
        UUID quizId,
        UUID userId,
        int totalQn,
        int correctAnswers,
        int incorrectAnswers,
        int unansweredQn,
        int score,
        int maxScore,
        double percentage,
        long durationSeconds,
        Instant completedAt,
        List<SubmittedAnswerResponse> answers
) {
}
