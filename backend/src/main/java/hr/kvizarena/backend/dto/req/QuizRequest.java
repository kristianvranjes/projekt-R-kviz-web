package hr.kvizarena.backend.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuizRequest(
        @NotBlank
        @Size(max=200) // maksimalan broj char za naslov
        String title,

        @Size(max=200) // maksimalan broj char za desc
        String description,

        @NotNull
        Boolean isPublic,

        @NotNull
        @Size(min=1, max=100)
        List<@NotNull @Valid QuestionRequest> questions
) {
}
