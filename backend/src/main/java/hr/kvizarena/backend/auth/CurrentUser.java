package hr.kvizarena.backend.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Parametar kontrolera tipa UUID dobiva ID prijavljenog korisnika iz tokena
 * (zaglavlje Authorization: Bearer ...), ili null ako korisnik nije prijavljen.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}
