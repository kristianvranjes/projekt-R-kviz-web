package hr.kvizarena.backend.dto.res;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SubmittedAnswerResponse(
        UUID questionId,
        String questionText,
        List<AnswerOptionResponse> options,
        List<UUID> selectedOptionIds,
        List<UUID> correctOptionIds,
        boolean correct,
        boolean timedOut,
        int earnedPts,
        int maxPts,
        Instant submittedAt
) {
}
