package hr.kvizarena.backend.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateTournamentRequest(
        @NotBlank(message = "Naziv turnira je obavezan.")
        @Size(max = 100)
        String name,

        @NotNull(message = "Odaberite kviz.")
        UUID quizId,

        @NotNull(message = "Odaberite veličinu turnira.")
        Integer size,

        @Min(value = 1, message = "Rok runde je barem 1 sat.")
        @Max(value = 168, message = "Rok runde je najviše 168 sati.")
        Integer roundHours
) {
}
