package hr.kvizarena.backend.dto.res;

import java.util.UUID;

public record AnswerOptionResponse(
        UUID id,
        String text
) {
}
