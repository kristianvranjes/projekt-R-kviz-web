package hr.kvizarena.backend.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubmittedAnswer {
    private UUID questionId;
    private List<UUID> selectedOptionIds = new ArrayList<>();
    private Instant submittedAt;
    private boolean correct;
    private boolean timeOut;
    private int earnedPts;
}
