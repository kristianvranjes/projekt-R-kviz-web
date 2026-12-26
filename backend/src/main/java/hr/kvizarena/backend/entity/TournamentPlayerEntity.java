package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "turnir_igrac")
@IdClass(TournamentPlayerEntity.Key.class)
@Getter
@Setter
public class TournamentPlayerEntity {
    @Id
    @Column(name = "turnir_id")
    private UUID tournamentId;

    @Id
    @Column(name = "korisnik_id")
    private UUID userId;

    /** redni broj u ždrijebu (1 = prvi); kod neriješenog prolazi manji broj */
    @Column(name = "nositelj")
    private Integer seed;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @NoArgsConstructor
    @EqualsAndHashCode
    @Getter
    @Setter
    public static class Key implements Serializable {
        private UUID tournamentId;
        private UUID userId;
    }
}
