package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sesija")
@Getter
@Setter
public class SessionEntity {
    @Id
    @Column(name = "token_hash")
    private String tokenHash;

    @Column(name = "korisnik_id", nullable = false)
    private UUID userId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "istjece_at", nullable = false)
    private Instant expiresAt;
}
