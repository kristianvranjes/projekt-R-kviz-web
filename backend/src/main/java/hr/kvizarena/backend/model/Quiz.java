package hr.kvizarena.backend.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Quiz {
    private UUID id;
    private UUID ownerId;
    private String title;
    private String description;
    private boolean isPublic;
    private Instant createdAt;
    private Instant updatedAt;

    private List<Question> questions = new ArrayList<>();
}
