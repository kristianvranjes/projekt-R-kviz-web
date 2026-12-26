package hr.kvizarena.backend.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** opponent je korisničko ime; ako je prazno, izazov može prihvatiti bilo tko s linkom. */
public record CreateDuelRequest(
        @NotNull(message = "Odaberite kviz.")
        UUID quizId,

        @Size(max = 30)
        String opponent
) {
}
