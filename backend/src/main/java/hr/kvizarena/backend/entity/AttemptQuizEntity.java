package hr.kvizarena.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Kopija kviza (JSON) s kojom se igra pokušaj. */
@Entity
@Table(name = "pokusaj_kviz")
@Getter
@Setter
public class AttemptQuizEntity {
    @Id
    @Column(name = "pokusaj_id")
    private UUID attemptId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sadrzaj", nullable = false)
    private String content;
}
