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
import hr.kvizarena.backend.mapper.AttemptMapper;
import hr.kvizarena.backend.mapper.QuizMapper;
import hr.kvizarena.backend.model.AttemptStatus;
import hr.kvizarena.backend.model.QuestionType;
import hr.kvizarena.backend.repository.memory.InMemoAttemptRepository;
import hr.kvizarena.backend.repository.memory.InMemoQuizRepository;
import hr.kvizarena.backend.repository.memory.InMemoResultRepository;
import hr.kvizarena.backend.service.AttemptService;
import hr.kvizarena.backend.service.QuizService;
import hr.kvizarena.backend.validator.QuizValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AttemptServiceTest {
    private AttemptService attemptService;
    private InMemoAttemptRepository attemptRepo;
    private QuizEditorResponse quiz;
    private UUID userId;

    @BeforeEach
    void setup() {
        InMemoQuizRepository quizRepo = new InMemoQuizRepository();
        QuizValidator validator = new QuizValidator();
        QuizMapper quizMapper = new QuizMapper();
        QuizService quizService = new QuizService(quizRepo, quizMapper, validator);
        attemptRepo = new InMemoAttemptRepository();
        attemptService = new AttemptService(attemptRepo, new InMemoResultRepository(), quizRepo,
                quizService, validator, new AttemptMapper(quizMapper));

        userId = UUID.randomUUID();
        // javni kviz s dva pitanja: T/N (10 bodova) i višestruki odabir (20 bodova)
        quiz = quizService.createQuiz(UUID.randomUUID(), new QuizRequest("Kviz", "", true, List.of(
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
        attemptRepo.findById(attempt.attemptId()).orElseThrow()
                .setCurrentQuestionStartedAt(Instant.now().minusSeconds(60));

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
