package hr.kvizarena.backend;

import hr.kvizarena.backend.dto.req.AnswerOptionRequest;
import hr.kvizarena.backend.dto.req.QuestionRequest;
import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.req.SubmitAnswerRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.dto.res.QuizResultResponse;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.ForbiddenException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.model.AttemptStatus;
import hr.kvizarena.backend.model.QuestionType;
import hr.kvizarena.backend.repository.AttemptJpaRepository;
import hr.kvizarena.backend.repository.AttemptRepository;
import hr.kvizarena.backend.service.AttemptService;
import hr.kvizarena.backend.service.QuizService;
import hr.kvizarena.backend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Pokušaji se spremaju u bazu, pa test radi sa Springom i bazom (docker compose up -d db).
// Transakcija se na kraju testa poništi.
@SpringBootTest
@Transactional
public class AttemptServiceTest {
    @Autowired private AttemptService attemptService;
    @Autowired private QuizService quizService;
    @Autowired private UserService userService;
    @Autowired private AttemptRepository attemptRepo;
    @Autowired private AttemptJpaRepository attemptEntities;
    private QuizEditorResponse quiz;
    private UUID userId;

    @BeforeEach
    void setup() {
        UUID ownerId = UUID.randomUUID();
        userId = UUID.randomUUID();
        userService.ensureExists(ownerId);
        userService.ensureExists(userId);
        // javni kviz s dva pitanja: T/N (10 bodova) i višestruki odabir (20 bodova)
        quiz = quizService.createQuiz(ownerId, new QuizRequest("Kviz", "", true, List.of(
                new QuestionRequest("Zemlja je okrugla.", QuestionType.TRUE_FALSE, 10, 10, List.of(
                        new AnswerOptionRequest("Točno", true),
                        new AnswerOptionRequest("Netočno", false))),
                new QuestionRequest("Programski jezici?", QuestionType.MULTIPLE_CHOICE, 10, 20, List.of(
                        new AnswerOptionRequest("Java", true),
                        new AnswerOptionRequest("Python", true),
                        new AnswerOptionRequest("HTML", false)))
        )));
    }

    private UUID optionId(int question, int option) {
        return quiz.questions().get(question).options().get(option).id();
    }

    private AttemptResponse answer(AttemptResponse attempt, List<UUID> selected) {
        return attemptService.submitAnswer(attempt.attemptId(), userId,
                new SubmitAnswerRequest(attempt.currentQuestion().id(), selected));
    }

    @Test
    void wholeQuizGivesCorrectResult() {
        AttemptResponse attempt = attemptService.startAttempt(quiz.id(), userId);
        assertEquals(AttemptStatus.IN_PROGRESS, attempt.status());
        assertNotNull(attempt.questionDeadline());

        attempt = answer(attempt, List.of(optionId(0, 0)));  // točno
        attempt = answer(attempt, List.of(optionId(1, 0)));  // samo jedan od dva točna = netočno
        assertEquals(AttemptStatus.COMPLETED, attempt.status());
        assertNull(attempt.currentQuestion());

        QuizResultResponse result = attemptService.getResult(attempt.attemptId(), userId);
        assertEquals(10, result.score());
        assertEquals(30, result.maxScore());
        assertEquals(1, result.correctAnswers());
        assertEquals(1, result.incorrectAnswers());
        assertEquals(2, result.answers().size());
        assertEquals(1, attemptService.getMyResults(userId).size());
    }

    @Test
    void lateAnswerCountsAsTimedOut() {
        AttemptResponse attempt = attemptService.startAttempt(quiz.id(), userId);
        // pomaknemo početak pitanja u prošlost, kao da je vrijeme isteklo
        var entity = attemptEntities.findById(attempt.attemptId()).orElseThrow();
        entity.setCurrentQuestionStartedAt(Instant.now().minusSeconds(60));
        attemptEntities.saveAndFlush(entity);

        answer(attempt, List.of(optionId(0, 0)));
        var saved = attemptRepo.findById(attempt.attemptId()).orElseThrow();
        assertEquals(1, saved.getCurrentQuestionIndex());
        assertEquals(0, saved.getScore());
        assertTrue(saved.getAnswers().get(0).isTimeOut());
    }

    @Test
    void wrongQuestionAndFinishedAttemptAreRejected() {
        AttemptResponse attempt = attemptService.startAttempt(quiz.id(), userId);
        assertThrows(ConflictException.class, () -> attemptService.submitAnswer(attempt.attemptId(), userId,
                new SubmitAnswerRequest(UUID.randomUUID(), List.of())));
        assertThrows(ConflictException.class, () -> attemptService.getResult(attempt.attemptId(), userId));

        AttemptResponse second = answer(attempt, List.of(optionId(0, 0)));
        AttemptResponse done = answer(second, List.of());
        assertThrows(ConflictException.class, () -> attemptService.submitAnswer(done.attemptId(), userId,
                new SubmitAnswerRequest(second.currentQuestion().id(), List.of())));
    }

    @Test
    void otherUsersCannotSeeAttempt() {
        AttemptResponse attempt = attemptService.startAttempt(quiz.id(), userId);
        assertThrows(NotFoundException.class, () -> attemptService.getAttempt(attempt.attemptId(), UUID.randomUUID()));
        assertThrows(NotFoundException.class, () -> attemptService.getAttempt(attempt.attemptId(), null));
        assertThrows(ForbiddenException.class, () -> attemptService.startAttempt(quiz.id(), null));
    }
}
