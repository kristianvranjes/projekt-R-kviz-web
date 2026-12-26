package hr.kvizarena.backend.entity;

import hr.kvizarena.backend.model.AttemptStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pokusaj")
@Getter
@Setter
public class AttemptEntity {
    @Id
    private UUID id;

    @Column(name = "kviz_id")
    private UUID quizId;

    @Column(name = "korisnik_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AttemptStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "trenutno_pitanje_od")
    private Instant currentQuestionStartedAt;

    @Column(name = "trenutno_pitanje", nullable = false)
    private int currentQuestionIndex;

    @Column(name = "bodovi", nullable = false)
    private int score;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<AttemptAnswerEntity> answers = new ArrayList<>();
}
