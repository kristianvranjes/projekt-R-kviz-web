package hr.kvizarena.backend.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AnswerOptionRequest(
        @NotBlank
        String text,

        @NotNull
        Boolean correct
) {}
