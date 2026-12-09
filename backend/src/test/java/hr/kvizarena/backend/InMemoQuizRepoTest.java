package hr.kvizarena.backend;

import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.repository.memory.InMemoQuizRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class InMemoQuizRepoTest {
    private InMemoQuizRepository repository;

    @BeforeEach
    void setup(){
        repository = new InMemoQuizRepository();
    }

    @Test
    void canSaveAndFindQuiz(){
        Quiz quiz = new Quiz();
        quiz.setId(UUID.randomUUID());
        quiz.setTitle("Test");
        repository.save(quiz);
        Quiz foundQuiz = repository.findById(quiz.getId()).orElseThrow();
        assertEquals(quiz.getId(), foundQuiz.getId());
        assertEquals(quiz.getTitle(), foundQuiz.getTitle());
    }

    @Test
    void returnEmptyWhenQuizNotExist(){
        assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void returnOnlyPublicQuiz(){
        Quiz publicQuiz = new Quiz();
        publicQuiz.setId(UUID.randomUUID());
        publicQuiz.setTitle("Public quiz");
        publicQuiz.setPublic(true);

        Quiz privateQuiz = new Quiz();
        privateQuiz.setId(UUID.randomUUID());
        privateQuiz.setTitle("Private quiz");
        privateQuiz.setPublic(false);

        repository.save(publicQuiz);
        repository.save(privateQuiz);

        assertEquals(1, repository.findAllPublic().size());
        assertEquals(publicQuiz.getId(), repository.findAllPublic().getFirst().getId());
    }

    @Test
    void canDeleteQuiz() {
        Quiz quiz = new Quiz();
        quiz.setId(UUID.randomUUID());
        repository.save(quiz);
        repository.deleteById(quiz.getId());
        assertFalse(repository.existsById(quiz.getId()));
    }

    @Test
    void canFindQuizByOwner() {
        UUID ownerId = UUID.randomUUID();
        Quiz quiz = new Quiz();
        quiz.setId(UUID.randomUUID());
        quiz.setOwnerId(ownerId);
        repository.save(quiz);
        assertEquals(1, repository.findByOwnerId(ownerId).size());
    }
}
