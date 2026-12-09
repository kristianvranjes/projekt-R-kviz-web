package hr.kvizarena.backend.dto.req;

import hr.kvizarena.backend.model.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record QuestionRequest(
        @NotBlank
        String text,

        @NotNull
        QuestionType type,

        @Min(5) // ovdje upisati min i max time limit restraint
        @Max(300)
        int timeLimitSeconds,

        @Min(1) // broj bodova koje pitanje moze dati
        @Max(1000)
        int points,

        @NotNull // broj odgovora na pitanju
        @Size(min=2,max=10)
        List<@NotNull @Valid AnswerOptionRequest> options

) {
}
