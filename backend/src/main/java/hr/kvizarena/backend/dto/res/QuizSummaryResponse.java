package hr.kvizarena.backend.dto.res;

import java.time.Instant;
import java.util.UUID;

// response koji se koristi za kratak summary kod prikaza kvizova
public record QuizSummaryResponse(
        UUID id,
        String title,
        String description,
        boolean isPublic,
        int questionCount,
        Instant createdAt
) {
}
