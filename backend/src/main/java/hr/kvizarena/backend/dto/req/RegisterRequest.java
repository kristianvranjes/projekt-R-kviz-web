package hr.kvizarena.backend.dto.req;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Korisničko ime je obavezno.")
        @Pattern(regexp = "[A-Za-z0-9_.-]{3,30}",
                message = "Korisničko ime ima 3 do 30 znakova: slova, brojke, _ . -")
        String username,

        @NotBlank(message = "Lozinka je obavezna.")
        @Size(min = 8, max = 72, message = "Lozinka mora imati 8 do 72 znaka.")
        String password,

        @Email(message = "Neispravna e-mail adresa.")
        @Size(max = 200)
        String email
) {
}
