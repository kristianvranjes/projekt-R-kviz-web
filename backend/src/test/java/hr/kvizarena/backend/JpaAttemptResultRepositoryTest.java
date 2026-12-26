package hr.kvizarena.backend;

import hr.kvizarena.backend.model.AttemptStatus;
import hr.kvizarena.backend.model.QuizAttempt;
import hr.kvizarena.backend.model.QuizResult;
import hr.kvizarena.backend.model.SubmittedAnswer;
import hr.kvizarena.backend.repository.AttemptRepository;
import hr.kvizarena.backend.repository.ResultRepository;
import hr.kvizarena.backend.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Zahtijeva pokrenutu bazu: docker compose up -d db */
@SpringBootTest
@Transactional
class JpaAttemptResultRepositoryTest {

    // iz V4 seed migracije
    private static final UUID QUIZ = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID Q1 = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID Q2 = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private static final UUID Q1_TRUE = UUID.fromString("30000000-0000-0000-0000-000000000101");
    private static final UUID Q2_JUPITER = UUID.fromString("30000000-0000-0000-0000-000000000202");

    @Autowired AttemptRepository attempts;
    @Autowired ResultRepository results;
    @Autowired UserService users;

    private QuizAttempt newAttempt(UUID userId) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        QuizAttempt a = new QuizAttempt();
        a.setId(UUID.randomUUID());
        a.setQuizId(QUIZ);
        a.setUserId(userId);
        a.setStartedAt(now);
        a.setCurrentQuestionStartedAt(now);
        return a;
    }

    @Test
    void spremaIUcitavaPokusajSOdgovorima() {
        UUID user = UUID.randomUUID();
        users.ensureExists(user);
        QuizAttempt a = newAttempt(user);
        attempts.save(a);

        // prvi odgovor, pa drugi; prvi se pritom mijenja (ažuriranje na mjestu)
        a.getAnswers().add(new SubmittedAnswer(Q1, List.of(Q1_TRUE), Instant.now(), true, false, 100));
        a.setCurrentQuestionIndex(1);
        attempts.save(a);
        a.getAnswers().set(0, new SubmittedAnswer(Q1, List.of(), Instant.now(), false, true, 0));
        a.getAnswers().add(new SubmittedAnswer(Q2, List.of(Q2_JUPITER), Instant.now(), true, false, 100));
        a.setScore(100);
        a.setStatus(AttemptStatus.COMPLETED);
        a.setCompletedAt(Instant.now());
        attempts.save(a);

        QuizAttempt loaded = attempts.findById(a.getId()).orElseThrow();
        assertEquals(AttemptStatus.COMPLETED, loaded.getStatus());
        assertEquals(100, loaded.getScore());
        assertEquals(2, loaded.getAnswers().size());
        assertEquals(Q1, loaded.getAnswers().get(0).getQuestionId());
        assertTrue(loaded.getAnswers().get(0).isTimeOut());
        assertTrue(loaded.getAnswers().get(0).getSelectedOptionIds().isEmpty());
        assertEquals(List.of(Q2_JUPITER), loaded.getAnswers().get(1).getSelectedOptionIds());

        assertEquals(1, attempts.findByUserId(user).size());
        assertEquals(1, attempts.findByUserIdAndQuizId(user, QUIZ).size());
        assertTrue(attempts.existsById(a.getId()));
    }

    @Test
    void spremaRezultatIOdgovoreCitaIzPokusaja() {
        UUID user = UUID.randomUUID();
        users.ensureExists(user);
        QuizAttempt a = newAttempt(user);
        a.setAnswers(new ArrayList<>(List.of(
                new SubmittedAnswer(Q1, List.of(Q1_TRUE), Instant.now(), true, false, 100))));
        attempts.save(a);

        QuizResult r = new QuizResult();
        r.setAttemptId(a.getId());
        r.setQuizId(QUIZ);
        r.setUserId(user);
        r.setTotalQn(3);
        r.setCorrectAnswers(1);
        r.setUnansweredQn(2);
        r.setScore(100);
        r.setMaxScore(400);
        r.setPercentage(25.0);
        r.setDurationSeconds(42);
        r.setCompletedAt(Instant.now());
        results.save(r);

        QuizResult loaded = results.findByAttemptId(a.getId()).orElseThrow();
        assertEquals(25.0, loaded.getPercentage());
        assertEquals(42, loaded.getDurationSeconds());
        assertEquals(1, loaded.getAnswers().size());
        assertEquals(1, results.findByUserId(user).size());

        attempts.deleteById(a.getId());
        assertFalse(attempts.existsById(a.getId()));
    }
}
