package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.SubmitAnswerRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.QuizResultResponse;
import hr.kvizarena.backend.dto.res.SubmittedAnswerResponse;
import hr.kvizarena.backend.entity.AttemptEntity;
import hr.kvizarena.backend.entity.AttemptQuizEntity;
import hr.kvizarena.backend.exception.BadRequestException;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.mapper.QuizMapper;
import hr.kvizarena.backend.model.AnswerOption;
import hr.kvizarena.backend.model.AttemptStatus;
import hr.kvizarena.backend.model.Question;
import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.model.QuizAttempt;
import hr.kvizarena.backend.model.QuizResult;
import hr.kvizarena.backend.model.SubmittedAnswer;
import hr.kvizarena.backend.repository.AttemptJpaRepository;
import hr.kvizarena.backend.repository.AttemptQuizJpaRepository;
import hr.kvizarena.backend.repository.AttemptRepository;
import hr.kvizarena.backend.repository.ResultRepository;
import hr.kvizarena.backend.validator.QuizValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Rješavanje kviza na poslužitelju: vrijeme i bodove računa poslužitelj,
 * a klijent točne odgovore vidi tek u rezultatu završenog pokušaja.
 */
@Service
@RequiredArgsConstructor
public class AttemptService {

    /** Tolerancija za kašnjenje mreže kod zadnje sekunde pitanja. */
    static final Duration GRACE = Duration.ofMillis(1500);

    private final QuizService quizService;
    private final QuizValidator quizValidator;
    private final AttemptRepository attempts;
    private final ResultRepository results;
    private final AttemptJpaRepository attemptLocks;
    private final AttemptQuizJpaRepository quizCopies;
    private final QuizSnapshots snapshots;
    private final QuizMapper mapper;
    private final ApplicationEventPublisher events;

    private record Loaded(QuizAttempt attempt, Quiz quiz) {}

    @Transactional
    public AttemptResponse startAttempt(UUID quizId, UUID userId) {
        quizValidator.validateLoggedIn(userId);
        Quiz quiz = quizService.getQuizToPlay(quizId, userId);
        QuizAttempt a = create(quiz, userId);
        return view(a, quiz);
    }

    /** Novi pokušaj nad kopijom kviza (koristi se i za dvoboje). */
    @Transactional
    public QuizAttempt create(Quiz quiz, UUID userId) {
        if (quiz.getQuestions().isEmpty()) throw new BadRequestException("Kviz nema pitanja.");
        Instant now = Instant.now();
        QuizAttempt a = new QuizAttempt();
        a.setId(UUID.randomUUID());
        a.setQuizId(quiz.getId());
        a.setUserId(userId);
        a.setStatus(AttemptStatus.IN_PROGRESS);
        a.setStartedAt(now);
        a.setCurrentQuestionStartedAt(now);
        attempts.save(a);

        AttemptQuizEntity copy = new AttemptQuizEntity();
        copy.setAttemptId(a.getId());
        copy.setContent(snapshots.toJson(quiz));
        quizCopies.save(copy);
        return a;
    }

    @Transactional
    public AttemptResponse getAttempt(UUID attemptId, UUID userId) {
        Loaded l = lockOwned(attemptId, userId);
        if (refresh(l, Instant.now())) attempts.save(l.attempt());
        return view(l.attempt(), l.quiz());
    }

    @Transactional
    public AttemptResponse submitAnswer(UUID attemptId, UUID userId, SubmitAnswerRequest req) {
        Loaded l = lockOwned(attemptId, userId);
        QuizAttempt a = l.attempt();
        Quiz quiz = l.quiz();
        Instant now = Instant.now();

        // igrač je tu, ali je odgovorio prekasno: pitanje je neodgovoreno, a sljedeće kreće sada
        if (a.getStatus() == AttemptStatus.IN_PROGRESS) {
            Question late = quiz.getQuestions().get(a.getCurrentQuestionIndex());
            if (late.getId().equals(req.questionId()) && now.isAfter(deadline(a, quiz).plus(GRACE))) {
                a.getAnswers().add(new SubmittedAnswer(late.getId(), new ArrayList<>(), now, false, true, 0));
                advance(a, quiz, now);
                attempts.save(a);
                return view(a, quiz);
            }
        }

        boolean changed = refresh(l, now);

        if (changed) attempts.save(a);
        // odgovor je stigao za pitanje kojem je upravo isteklo vrijeme: samo vrati novo stanje
        boolean justTimedOut = changed && a.getAnswers().stream()
                .anyMatch(x -> x.getQuestionId().equals(req.questionId()) && x.isTimeOut());
        if (justTimedOut) return view(a, quiz);
        if (a.getStatus() != AttemptStatus.IN_PROGRESS) throw new ConflictException("Pokušaj je već završen.");
        Question current = quiz.getQuestions().get(a.getCurrentQuestionIndex());
        if (!current.getId().equals(req.questionId()))
            throw new ConflictException("Odgovor ne pripada trenutnom pitanju.");

        Set<UUID> optionIds = current.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
        Set<UUID> selected = new LinkedHashSet<>(req.selectedOptionIds());
        if (!optionIds.containsAll(selected)) throw new BadRequestException("Nepoznata opcija odgovora.");
        Set<UUID> correctIds = current.getOptions().stream().filter(AnswerOption::isCorrect)
                .map(AnswerOption::getId).collect(Collectors.toSet());
        boolean correct = selected.equals(correctIds);
        int earned = points(current, correct);

        a.getAnswers().add(new SubmittedAnswer(current.getId(), new ArrayList<>(selected), now, correct, false, earned));
        a.setScore(a.getScore() + earned);
        advance(a, quiz, now);
        attempts.save(a);
        return view(a, quiz);
    }

    /** Završava pitanja kojima je isteklo vrijeme (npr. kad igrač zatvori stranicu). */
    @Transactional
    public void refresh(UUID attemptId) {
        attemptLocks.lockById(attemptId).ifPresent(e -> {
            Loaded l = new Loaded(attempts.findById(attemptId).orElseThrow(), quizOf(attemptId));
            if (refresh(l, Instant.now())) attempts.save(l.attempt());
        });
    }

    @Transactional(readOnly = true)
    public QuizResultResponse getResult(UUID attemptId, UUID userId) {
        QuizAttempt a = attempts.findById(attemptId)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Pokušaj nije pronađen."));
        if (a.getStatus() == AttemptStatus.IN_PROGRESS) throw new ConflictException("Pokušaj još traje.");
        QuizResult r = results.findByAttemptId(attemptId)
                .orElseThrow(() -> new NotFoundException("Rezultat nije pronađen."));
        return toResponse(r, quizOf(attemptId));
    }

    @Transactional(readOnly = true)
    public List<QuizResultResponse> getMyResults(UUID userId) {
        quizValidator.validateLoggedIn(userId);
        return results.findByUserId(userId).stream()
                .map(r -> toResponse(r, quizOf(r.getAttemptId())))
                .toList();
    }

    /** Rezultat pokušaja bez provjere vlasnika (za dvoboje). */
    @Transactional(readOnly = true)
    public QuizResult resultOf(UUID attemptId) {
        return results.findByAttemptId(attemptId).orElse(null);
    }

    @Transactional(readOnly = true)
    public QuizAttempt attemptOf(UUID attemptId) {
        return attempts.findById(attemptId).orElse(null);
    }

    /** Bodovi za pitanje. Bodovanje ovisno o brzini (1.5.5) može se dodati ovdje. */
    static int points(Question q, boolean correct) {
        return correct ? q.getPts() : 0;
    }

    private Loaded lockOwned(UUID attemptId, UUID userId) {
        AttemptEntity e = attemptLocks.lockById(attemptId)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Pokušaj nije pronađen."));
        return new Loaded(attempts.findById(e.getId()).orElseThrow(), quizOf(e.getId()));
    }

    private Quiz quizOf(UUID attemptId) {
        return quizCopies.findById(attemptId).map(c -> snapshots.fromJson(c.getContent()))
                .orElseThrow(() -> new NotFoundException("Kviz pokušaja nije pronađen."));
    }

    private static Instant deadline(QuizAttempt a, Quiz quiz) {
        Question q = quiz.getQuestions().get(a.getCurrentQuestionIndex());
        return a.getCurrentQuestionStartedAt().plusSeconds(q.getTimeLimitSeconds());
    }

    /** Pitanja kojima je isteklo vrijeme bilježi kao neodgovorena. Vraća true ako se nešto promijenilo. */
    private boolean refresh(Loaded l, Instant now) {
        QuizAttempt a = l.attempt();
        boolean changed = false;
        while (a.getStatus() == AttemptStatus.IN_PROGRESS) {
            Instant deadline = deadline(a, l.quiz());
            if (!now.isAfter(deadline.plus(GRACE))) break;
            Question q = l.quiz().getQuestions().get(a.getCurrentQuestionIndex());
            a.getAnswers().add(new SubmittedAnswer(q.getId(), new ArrayList<>(), deadline, false, true, 0));
            advance(a, l.quiz(), deadline);
            changed = true;
        }
        return changed;
    }

    private void advance(QuizAttempt a, Quiz quiz, Instant nextStart) {
        a.setCurrentQuestionIndex(a.getCurrentQuestionIndex() + 1);
        if (a.getCurrentQuestionIndex() >= quiz.getQuestions().size()) {
            a.setStatus(AttemptStatus.COMPLETED);
            a.setCompletedAt(nextStart);
            a.setCurrentQuestionStartedAt(null);
            attempts.save(a);
            results.save(buildResult(a, quiz));
            events.publishEvent(new AttemptCompletedEvent(a.getId()));
        } else {
            a.setCurrentQuestionStartedAt(nextStart);
        }
    }

    private static QuizResult buildResult(QuizAttempt a, Quiz quiz) {
        int total = quiz.getQuestions().size();
        int correct = (int) a.getAnswers().stream().filter(SubmittedAnswer::isCorrect).count();
        int unanswered = total - (int) a.getAnswers().stream()
                .filter(x -> x.getSelectedOptionIds() != null && !x.getSelectedOptionIds().isEmpty()).count();
        int maxScore = quiz.getQuestions().stream().mapToInt(Question::getPts).sum();

        QuizResult r = new QuizResult();
        r.setAttemptId(a.getId());
        r.setQuizId(a.getQuizId());
        r.setUserId(a.getUserId());
        r.setTotalQn(total);
        r.setCorrectAnswers(correct);
        r.setUnansweredQn(unanswered);
        r.setIncorrectAnswers(total - correct - unanswered);
        r.setScore(a.getScore());
        r.setMaxScore(maxScore);
        r.setPercentage(maxScore == 0 ? 0 : a.getScore() * 100.0 / maxScore);
        r.setDurationSeconds(Math.max(0, Duration.between(a.getStartedAt(), a.getCompletedAt()).toSeconds()));
        r.setCompletedAt(a.getCompletedAt());
        r.setAnswers(a.getAnswers());
        return r;
    }

    private AttemptResponse view(QuizAttempt a, Quiz quiz) {
        boolean running = a.getStatus() == AttemptStatus.IN_PROGRESS;
        return new AttemptResponse(
                a.getId(),
                a.getQuizId(),
                a.getStatus(),
                a.getCurrentQuestionIndex(),
                quiz.getQuestions().size(),
                a.getStartedAt(),
                running ? deadline(a, quiz) : null,
                Instant.now(),
                running ? mapper.toQuestionResponse(quiz.getQuestions().get(a.getCurrentQuestionIndex())) : null);
    }

    private QuizResultResponse toResponse(QuizResult r, Quiz quiz) {
        List<SubmittedAnswerResponse> answers = new ArrayList<>();
        for (Question q : quiz.getQuestions()) {
            SubmittedAnswer s = r.getAnswers().stream()
                    .filter(x -> x.getQuestionId().equals(q.getId())).findFirst().orElse(null);
            answers.add(new SubmittedAnswerResponse(
                    q.getId(),
                    q.getText(),
                    q.getOptions().stream().map(mapper::toAnswerOptionResponse).toList(),
                    s == null ? List.of() : s.getSelectedOptionIds(),
                    q.getOptions().stream().filter(AnswerOption::isCorrect).map(AnswerOption::getId).toList(),
                    s != null && s.isCorrect(),
                    s != null && s.isTimeOut(),
                    s == null ? 0 : s.getEarnedPts(),
                    q.getPts(),
                    s == null ? null : s.getSubmittedAt()));
        }
        return new QuizResultResponse(r.getAttemptId(), r.getQuizId(), r.getUserId(), r.getTotalQn(),
                r.getCorrectAnswers(), r.getIncorrectAnswers(), r.getUnansweredQn(), r.getScore(),
                r.getMaxScore(), r.getPercentage(), r.getDurationSeconds(), r.getCompletedAt(), answers);
    }
}
