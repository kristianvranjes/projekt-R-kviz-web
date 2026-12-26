package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "odgovor_pokusaja")
@Getter
@Setter
public class AttemptAnswerEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pokusaj_id", nullable = false)
    private AttemptEntity attempt;

    @Column(name = "pitanje_id", nullable = false)
    private UUID questionId;

    @Column(name = "redni_broj", nullable = false)
    private int orderIndex;

    @Column(name = "predan_at")
    private Instant submittedAt;

    @Column(name = "tocan", nullable = false)
    private boolean correct;

    @Column(name = "isteklo_vrijeme", nullable = false)
    private boolean timeOut;

    @Column(name = "bodovi", nullable = false)
    private int earnedPoints;

    @ElementCollection
    @CollectionTable(name = "odgovor_opcija", joinColumns = @JoinColumn(name = "odgovor_id"))
    @OrderColumn(name = "redni_broj")
    @Column(name = "opcija_id", nullable = false)
    private List<UUID> selectedOptionIds = new ArrayList<>();
}
