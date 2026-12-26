package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "turnir")
@Getter
@Setter
public class TournamentEntity {
    @Id
    private UUID id;

    @Column(name = "kod", nullable = false)
    private String code;

    @Column(name = "naziv", nullable = false)
    private String name;

    @Column(name = "kviz_id")
    private UUID quizId;

    @Column(name = "naziv_kviza", nullable = false)
    private String quizTitle;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sadrzaj", nullable = false)
    private String content;

    @Column(name = "organizator_id", nullable = false)
    private UUID organizerId;

    @Column(name = "velicina", nullable = false)
    private int size;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TournamentStatus status;

    @Column(name = "rok_runde_sati", nullable = false)
    private int roundHours;

    @Column(name = "pobjednik_id")
    private UUID winnerId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    public int rounds() {
        return Integer.numberOfTrailingZeros(size);
    }
}
