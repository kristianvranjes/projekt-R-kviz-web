package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.ResultEntity;
import hr.kvizarena.backend.model.QuizResult;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Rezultat se sprema u tablicu rezultat, a njegovi odgovori se ne dupliciraju:
 * čitaju se iz odgovora pripadnog pokušaja (odgovor_pokusaja).
 * Zato pokušaj s odgovorima treba spremiti prije rezultata.
 */
@Repository
@Primary
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JpaResultRepository implements ResultRepository {

    private final ResultJpaRepository jpa;
    private final AttemptJpaRepository attempts;

    @Override
    @Transactional
    public QuizResult save(QuizResult result) {
        ResultEntity e = jpa.findById(result.getAttemptId()).orElseGet(ResultEntity::new);
        e.setAttemptId(result.getAttemptId());
        e.setQuizId(result.getQuizId());
        e.setUserId(result.getUserId());
        e.setTotalQuestions(result.getTotalQn());
        e.setCorrectAnswers(result.getCorrectAnswers());
        e.setIncorrectAnswers(result.getIncorrectAnswers());
        e.setUnansweredQuestions(result.getUnansweredQn());
        e.setScore(result.getScore());
        e.setMaxScore(result.getMaxScore());
        e.setPercentage(result.getPercentage());
        e.setDurationSeconds(result.getDurationSeconds());
        e.setCompletedAt(result.getCompletedAt());
        return toModel(jpa.save(e));
    }

    @Override
    public Optional<QuizResult> findByAttemptId(UUID attemptId) {
        return jpa.findById(attemptId).map(this::toModel);
    }

    @Override
    public List<QuizResult> findByUserId(UUID userId) {
        return jpa.findByUserIdOrderByCompletedAtDesc(userId).stream().map(this::toModel).toList();
    }

    @Override
    public List<QuizResult> findByQuizId(UUID quizId) {
        return jpa.findByQuizIdOrderByCompletedAtDesc(quizId).stream().map(this::toModel).toList();
    }

    @Override
    public List<QuizResult> findAll() {
        return jpa.findAll().stream().map(this::toModel).toList();
    }

    private QuizResult toModel(ResultEntity e) {
        QuizResult r = new QuizResult();
        r.setAttemptId(e.getAttemptId());
        r.setQuizId(e.getQuizId());
        r.setUserId(e.getUserId());
        r.setTotalQn(e.getTotalQuestions());
        r.setCorrectAnswers(e.getCorrectAnswers());
        r.setIncorrectAnswers(e.getIncorrectAnswers());
        r.setUnansweredQn(e.getUnansweredQuestions());
        r.setScore(e.getScore());
        r.setMaxScore(e.getMaxScore());
        r.setPercentage(e.getPercentage());
        r.setDurationSeconds(e.getDurationSeconds());
        r.setCompletedAt(e.getCompletedAt());
        r.setAnswers(attempts.findById(e.getAttemptId())
                .map(JpaAttemptRepository::toAnswers)
                .orElseGet(ArrayList::new));
        return r;
    }
}
