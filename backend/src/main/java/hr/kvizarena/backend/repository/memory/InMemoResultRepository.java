package hr.kvizarena.backend.repository.memory;

import hr.kvizarena.backend.model.QuizResult;
import hr.kvizarena.backend.repository.ResultRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoResultRepository implements ResultRepository {

    private final ConcurrentMap<UUID, QuizResult> storage = new ConcurrentHashMap<>();

    @Override
    public QuizResult save(QuizResult result) {
        storage.put(result.getAttemptId(), result);
        return result;
    }

    @Override
    public Optional<QuizResult> findByAttemptId(UUID attemptId) {
        return Optional.ofNullable(storage.get(attemptId));
    }

    @Override
    public List<QuizResult> findByUserId(UUID userId) {
        return storage.values().stream().filter(
                result->userId.equals(result.getUserId())
        ).toList();
    }

    @Override
    public List<QuizResult> findByQuizId(UUID quizId) {
        return storage.values().stream().filter(
                result->quizId.equals(result.getQuizId())
        ).toList();
    }

    @Override
    public List<QuizResult> findAll() {
        return List.copyOf(storage.values());
    }
}
