package hr.kvizarena.backend.dto.res;

import java.util.List;
import java.util.UUID;

public record QuizEditorResponse(
        UUID id,
        String title,
        String description,
        boolean isPublic,
        List<QuestionEditorResponse> questions
) {
}
