package hr.kvizarena.backend.dto.res;

import hr.kvizarena.backend.model.QuestionType;

import java.util.List;
import java.util.UUID;

public record QuestionEditorResponse(
        UUID id,
        String text,
        QuestionType type,
        int timeLimitSeconds,
        int pts,
        List<AnswerOptionEditorResponse> options
) {
}
