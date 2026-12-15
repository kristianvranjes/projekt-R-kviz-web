package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "kviz")
@Getter
@Setter
public class QuizEntity {
    @Id
    private UUID id;

    @Column(name = "autor_id", nullable = false)
    private UUID ownerId;

    @Column(name = "naziv", nullable = false)
    private String title;

    @Column(name = "opis")
    private String description;

    @Column(name = "javni", nullable = false)
    private boolean publicQuiz;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<QuestionEntity> questions = new ArrayList<>();
}