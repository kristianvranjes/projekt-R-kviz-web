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
public class QuizAttempt {
    private UUID id;
    private UUID quizId;
    private UUID userId;
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;
    private Instant startedAt;
    private Instant completedAt;
    private Instant currentQuestionStartedAt;
    private int currentQuestionIndex;
    private int score;
    private List<SubmittedAnswer> answers = new ArrayList<>();
}
