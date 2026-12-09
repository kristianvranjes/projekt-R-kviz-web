package hr.kvizarena.backend.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SubmitAnswerRequest(
        @NotNull
        UUID questionId,

        @NotNull
        @Size(max = 10)
        List<@NotNull UUID> selectedOptionIds
) {
}
