package hr.kvizarena.backend.dto.res;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// response koji se koristi za općenito prikazivanje kviza zajedno s pitanjima
public record QuizResponse(
        UUID id,
        UUID ownerId,
        String title,
        String description,
        boolean isPublic,
        Instant createdAt,
        Instant updatedAt,
        List<QuestionResponse> questions
) {
}
