package hr.kvizarena.backend.dto.res;

import java.util.UUID;

public record AnswerOptionEditorResponse(
        UUID id,
        String text,
        boolean correct
) {
}
