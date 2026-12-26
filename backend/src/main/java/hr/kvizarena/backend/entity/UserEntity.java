package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "korisnik")
@Getter
@Setter
public class UserEntity {
    @Id
    private UUID id;

    @Column(name = "korisnicko_ime")
    private String username;

    @Column(name = "email")
    private String email;

    @Column(name = "lozinka_hash")
    private String passwordHash;

    @Column(name = "ime", nullable = false)
    private String name;

    @Column(name = "elo", nullable = false)
    private int elo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Ime za prikaz: korisničko ime, a za stare goste upisano ime. */
    public String displayName() {
        return username != null ? username : name;
    }
}
