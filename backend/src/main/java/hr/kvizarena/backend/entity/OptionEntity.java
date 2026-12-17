package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "opcija")
@Getter
@Setter
public class OptionEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitanje_id", nullable = false)
    private QuestionEntity question;

    @Column(name = "tekst", nullable = false)
    private String text;

    @Column(name = "tocna", nullable = false)
    private boolean correct;

    @Column(name = "redni_broj", nullable = false)
    private int orderIndex;
}