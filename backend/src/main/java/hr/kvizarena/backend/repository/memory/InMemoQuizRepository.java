package hr.kvizarena.backend.repository.memory;

import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.repository.QuizRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoQuizRepository implements QuizRepository {

    private final ConcurrentMap<UUID, Quiz> storage = new ConcurrentHashMap<>();

    @Override
    public Quiz save(Quiz quiz) {
        storage.put(quiz.getId(), quiz);
        return quiz;
    }

    @Override
    public Optional<Quiz> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Quiz> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public List<Quiz> findAllPublic() {
        return storage.values().stream().filter(Quiz::isPublic).toList();
    }

    @Override
    public List<Quiz> findByOwnerId(UUID ownerId) {
        return storage.values().stream().filter(
                quiz->ownerId.equals(quiz.getOwnerId())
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
