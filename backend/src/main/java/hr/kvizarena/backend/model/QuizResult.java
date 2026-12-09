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
public class QuizResult {
    private UUID attemptId;
    private UUID quizId;
    private UUID userId;
    private int totalQn;
    private int correctAnswers;
    private int incorrectAnswers;
    private int unansweredQn;
    private int score;
    private int maxScore;
    private double percentage;
    private long durationSeconds;
    private Instant completedAt;
    private List<SubmittedAnswer> answers = new ArrayList<>();
}
