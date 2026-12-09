package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.model.QuizAttempt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttemptRepository {
    QuizAttempt save(QuizAttempt attempt);
    Optional<QuizAttempt> findById(UUID id);
    List<QuizAttempt> findAll();
    List<QuizAttempt> findByUserId(UUID userId);
    List<QuizAttempt> findByQuizId(UUID quizId);
    List<QuizAttempt> findByUserIdAndQuizId(UUID userId, UUID quizId);
    boolean existsById(UUID id);
    void deleteById(UUID id);
}
