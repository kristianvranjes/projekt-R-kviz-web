package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.model.Quiz;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuizRepository {
    Quiz save(Quiz quiz);
    Optional<Quiz> findById(UUID id);
    List<Quiz> findAll();
    List<Quiz> findAllPublic();
    List<Quiz> findByOwnerId(UUID ownerId);
    boolean existsById(UUID id);
    void deleteById(UUID id);
}
