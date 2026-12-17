package hr.kvizarena.backend.entity;

import hr.kvizarena.backend.model.QuestionType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pitanje")
@Getter
@Setter
public class QuestionEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kviz_id", nullable = false)
    private QuizEntity quiz;

    @Column(name = "tekst", nullable = false)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "tip", nullable = false)
    private QuestionType type;

    @Column(name = "vrijeme_s", nullable = false)
    private int timeLimitSeconds;

    @Column(name = "bodovi", nullable = false)
    private int points;

    @Column(name = "redni_broj", nullable = false)
    private int orderIndex;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<OptionEntity> options = new ArrayList<>();
}