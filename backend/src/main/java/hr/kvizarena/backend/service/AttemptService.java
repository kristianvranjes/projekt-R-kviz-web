package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.SubmitAnswerRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.QuizResultResponse;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.mapper.AttemptMapper;
import hr.kvizarena.backend.model.*;
import hr.kvizarena.backend.repository.AttemptRepository;
import hr.kvizarena.backend.repository.QuizRepository;
import hr.kvizarena.backend.repository.ResultRepository;
import hr.kvizarena.backend.validator.QuizValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AttemptService {
    // odgovor koji stigne malo nakon isteka vremena još se priznaje (kašnjenje mreže)
    private static final Duration NETWORK_TOLERANCE = Duration.ofMillis(1500);

    private final AttemptRepository attemptRepo;
    private final ResultRepository resultRepo;
    private final QuizRepository quizRepo;
    private final QuizService quizService;
    private final QuizValidator quizValidator;
    private final AttemptMapper attemptMapper;

    // pokušaj smije vidjeti samo korisnik koji ga je započeo; ostalima javljamo da ne postoji
    private QuizAttempt findMyAttempt(UUID attemptId, UUID userId) {
        QuizAttempt attempt = attemptRepo.findById(attemptId).orElse(null);
        if (attempt == null || !attempt.getUserId().equals(userId))
            throw new NotFoundException("Pokušaj nije pronađen.");
        return attempt;
    }

    private Quiz findQuiz(UUID quizId) {
        return quizRepo.findById(quizId).orElseThrow(
                () -> new NotFoundException("Kviz nije pronađen: " + quizId)
        );
    }

    private Question getCurrentQuestion(Quiz quiz, QuizAttempt attempt) {
        int index = attempt.getCurrentQuestionIndex();
        if (index >= quiz.getQuestions().size())
            throw new ConflictException("Kviz je promijenjen tijekom rješavanja.");
        return quiz.getQuestions().get(index);
    }

    // odgovor je točan ako je odabrano točno ono što je točno: ni više ni manje
    private boolean isCorrect(Question question, List<UUID> selectedIds) {
        Set<UUID> correctIds = new HashSet<>();
        for (AnswerOption option : question.getOptions()) {
            if (option.isCorrect())
                correctIds.add(option.getId());
        }
        return correctIds.equals(new HashSet<>(selectedIds));
    }

    private QuizResult createResult(QuizAttempt attempt, Quiz quiz) {
        int maxScore = 0;
        for (Question question : quiz.getQuestions()) {
            maxScore += question.getPts();
        }

        int correct = 0;
        int unanswered = 0;
        for (SubmittedAnswer answer : attempt.getAnswers()) {
            if (answer.isCorrect())
                correct++;
            else if (answer.getSelectedOptionIds().isEmpty())
                unanswered++;
        }
        int total = quiz.getQuestions().size();

        QuizResult result = new QuizResult();
        result.setAttemptId(attempt.getId());
        result.setQuizId(attempt.getQuizId());
        result.setUserId(attempt.getUserId());
        result.setTotalQn(total);
        result.setCorrectAnswers(correct);
        result.setIncorrectAnswers(total - correct - unanswered);
        result.setUnansweredQn(unanswered);
        result.setScore(attempt.getScore());
        result.setMaxScore(maxScore);
        result.setPercentage(maxScore == 0 ? 0 : attempt.getScore() * 100.0 / maxScore);
        result.setDurationSeconds(Duration.between(attempt.getStartedAt(), attempt.getCompletedAt()).getSeconds());
        result.setCompletedAt(attempt.getCompletedAt());
        result.setAnswers(attempt.getAnswers());
        return result;
    }

    public AttemptResponse startAttempt(UUID quizId, UUID userId) {
        quizValidator.validateLoggedIn(userId);
        Quiz quiz = quizService.getQuizToPlay(quizId, userId);

        Instant now = Instant.now();
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId(UUID.randomUUID());
        attempt.setQuizId(quiz.getId());
        attempt.setUserId(userId);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setStartedAt(now);
        attempt.setCurrentQuestionIndex(0);
        attempt.setCurrentQuestionStartedAt(now);

        attemptRepo.save(attempt);
        return attemptMapper.toAttemptResponse(attempt, quiz);
    }

    public AttemptResponse getAttempt(UUID attemptId, UUID userId) {
        QuizAttempt attempt = findMyAttempt(attemptId, userId);
        Quiz quiz = findQuiz(attempt.getQuizId());
        return attemptMapper.toAttemptResponse(attempt, quiz);
    }

    // synchronized: dvije brze predaje istog odgovora ne smiju obje proći
    public synchronized AttemptResponse submitAnswer(UUID attemptId, UUID userId, SubmitAnswerRequest req) {
        QuizAttempt attempt = findMyAttempt(attemptId, userId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS)
            throw new ConflictException("Pokušaj je već završen.");

        Quiz quiz = findQuiz(attempt.getQuizId());
        Question question = getCurrentQuestion(quiz, attempt);
        if (!question.getId().equals(req.questionId()))
            throw new ConflictException("Odgovor ne pripada trenutnom pitanju.");

        // vrijeme mjeri server, ne preglednik
        Instant now = Instant.now();
        Instant deadline = attempt.getCurrentQuestionStartedAt().plusSeconds(question.getTimeLimitSeconds());
        boolean timedOut = now.isAfter(deadline.plus(NETWORK_TOLERANCE));
        List<UUID> selected = timedOut ? List.of() : req.selectedOptionIds();
        boolean correct = !timedOut && isCorrect(question, selected);
        int earned = correct ? question.getPts() : 0;

        SubmittedAnswer answer = new SubmittedAnswer();
        answer.setQuestionId(question.getId());
        answer.setSelectedOptionIds(selected);
        answer.setSubmittedAt(now);
        answer.setCorrect(correct);
        answer.setTimeOut(timedOut);
        answer.setEarnedPts(earned);
        attempt.getAnswers().add(answer);

        // prijelaz na sljedeće pitanje ili kraj kviza
        attempt.setScore(attempt.getScore() + earned);
        attempt.setCurrentQuestionIndex(attempt.getCurrentQuestionIndex() + 1);
        attempt.setCurrentQuestionStartedAt(now);
        if (attempt.getCurrentQuestionIndex() >= quiz.getQuestions().size()) {
            attempt.setStatus(AttemptStatus.COMPLETED);
            attempt.setCompletedAt(now);
            resultRepo.save(createResult(attempt, quiz));
        }

        attemptRepo.save(attempt);
        return attemptMapper.toAttemptResponse(attempt, quiz);
    }

    public QuizResultResponse getResult(UUID attemptId, UUID userId) {
        QuizAttempt attempt = findMyAttempt(attemptId, userId);
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS)
            throw new ConflictException("Pokušaj još traje.");

        QuizResult result = resultRepo.findByAttemptId(attemptId).orElseThrow(
                () -> new NotFoundException("Rezultat nije pronađen.")
        );
        Quiz quiz = quizRepo.findById(result.getQuizId()).orElse(null); // null ako je kviz u međuvremenu obrisan
        return attemptMapper.toResultResponse(result, quiz);
    }

    public List<QuizResultResponse> getMyResults(UUID userId) {
        quizValidator.validateLoggedIn(userId);
        List<QuizResult> results = new ArrayList<>(resultRepo.findByUserId(userId));
        results.sort(Comparator.comparing(QuizResult::getCompletedAt).reversed());

        List<QuizResultResponse> responses = new ArrayList<>();
        for (QuizResult result : results) {
            Quiz quiz = quizRepo.findById(result.getQuizId()).orElse(null);
            responses.add(attemptMapper.toResultResponse(result, quiz));
        }
        return responses;
    }
}
