package hr.kvizarena.backend.repository.memory;

import hr.kvizarena.backend.model.QuizAttempt;
import hr.kvizarena.backend.repository.AttemptRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoAttemptRepository implements AttemptRepository {

    private final ConcurrentMap<UUID, QuizAttempt> storage = new ConcurrentHashMap<>();

    @Override
    public QuizAttempt save(QuizAttempt attempt) {
        storage.put(attempt.getId(), attempt);
        return attempt;
    }

    @Override
    public Optional<QuizAttempt> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<QuizAttempt> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public List<QuizAttempt> findByUserId(UUID userId) {
        return storage.values().stream().filter(
                attempt -> userId.equals(attempt.getUserId())
        ).toList();
    }

    @Override
    public List<QuizAttempt> findByQuizId(UUID quizId) {
        return storage.values().stream().filter(
                attempt -> quizId.equals(attempt.getQuizId())
        ).toList();
    }

    @Override
    public List<QuizAttempt> findByUserIdAndQuizId(UUID userId, UUID quizId) {
        return storage.values().stream().filter(
                attempt -> userId.equals(attempt.getUserId())
        ).filter(
                attempt -> quizId.equals(attempt.getQuizId())
        ).toList();
    }

    @Override
    public boolean existsById(UUID id) {
        return storage.containsKey(id);
    }

    @Override
    public void deleteById(UUID id) {
        storage.remove(id);
    }
}
