package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rezultat")
@Getter
@Setter
public class ResultEntity {
    @Id
    @Column(name = "pokusaj_id")
    private UUID attemptId;

    @Column(name = "kviz_id")
    private UUID quizId;

    @Column(name = "korisnik_id", nullable = false)
    private UUID userId;

    @Column(name = "ukupno_pitanja", nullable = false)
    private int totalQuestions;

    @Column(name = "tocni", nullable = false)
    private int correctAnswers;

    @Column(name = "netocni", nullable = false)
    private int incorrectAnswers;

    @Column(name = "neodgovoreni", nullable = false)
    private int unansweredQuestions;

    @Column(name = "bodovi", nullable = false)
    private int score;

    @Column(name = "max_bodovi", nullable = false)
    private int maxScore;

    @Column(name = "postotak", nullable = false)
    private double percentage;

    @Column(name = "trajanje_s", nullable = false)
    private long durationSeconds;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;
}
