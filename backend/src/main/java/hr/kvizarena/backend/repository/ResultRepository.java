package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.model.QuizResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResultRepository {
    QuizResult save(QuizResult result);
    Optional<QuizResult> findByAttemptId(UUID attemptId);
    List<QuizResult> findByUserId(UUID userId);
    List<QuizResult> findByQuizId(UUID quizId);
    List<QuizResult> findAll();
}
