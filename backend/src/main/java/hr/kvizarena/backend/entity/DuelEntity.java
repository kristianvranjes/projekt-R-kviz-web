package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dvoboj")
@Getter
@Setter
public class DuelEntity {
    @Id
    private UUID id;

    @Column(name = "kod", nullable = false)
    private String code;

    @Column(name = "kviz_id")
    private UUID quizId;

    @Column(name = "naziv_kviza", nullable = false)
    private String quizTitle;

    /** kopija kviza; oba igrača igraju ista pitanja i nakon uređivanja kviza */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sadrzaj", nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DuelStatus status;

    @Column(name = "izazivac_id")
    private UUID challengerId;

    @Column(name = "protivnik_id")
    private UUID opponentId;

    @Column(name = "pokusaj_izazivaca")
    private UUID challengerAttemptId;

    @Column(name = "pokusaj_protivnika")
    private UUID opponentAttemptId;

    @Column(name = "rok")
    private Instant deadline;

    @Column(name = "pobjednik_id")
    private UUID winnerId;

    @Column(name = "nerijeseno", nullable = false)
    private boolean draw;

    @Column(name = "elo_promjena_izazivaca")
    private Integer challengerEloChange;

    @Column(name = "elo_promjena_protivnika")
    private Integer opponentEloChange;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "turnir_id")
    private UUID tournamentId;

    @Column(name = "runda")
    private Integer round;

    @Column(name = "pozicija")
    private Integer position;

    public boolean isParticipant(UUID userId) {
        return userId != null && (userId.equals(challengerId) || userId.equals(opponentId));
    }
}
