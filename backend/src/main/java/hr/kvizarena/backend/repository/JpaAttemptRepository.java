package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.AttemptAnswerEntity;
import hr.kvizarena.backend.entity.AttemptEntity;
import hr.kvizarena.backend.model.QuizAttempt;
import hr.kvizarena.backend.model.SubmittedAnswer;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@Primary
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JpaAttemptRepository implements AttemptRepository {

    private final AttemptJpaRepository jpa;

    @Override
    @Transactional
    public QuizAttempt save(QuizAttempt attempt) {
        AttemptEntity e = jpa.findById(attempt.getId()).orElseGet(AttemptEntity::new);
        e.setId(attempt.getId());
        e.setQuizId(attempt.getQuizId());
        e.setUserId(attempt.getUserId());
        e.setStatus(attempt.getStatus());
        e.setStartedAt(attempt.getStartedAt());
        e.setCompletedAt(attempt.getCompletedAt());
        e.setCurrentQuestionStartedAt(attempt.getCurrentQuestionStartedAt());
        e.setCurrentQuestionIndex(attempt.getCurrentQuestionIndex());
        e.setScore(attempt.getScore());
        syncAnswers(e, attempt.getAnswers());
        return toModel(jpa.save(e));
    }

    /**
     * Postojeće odgovore ažurira na mjestu (po pitanju) umjesto brisanja i ponovnog
     * umetanja, jer Hibernate radi INSERT prije DELETE, što bi srušilo
     * unique (pokusaj_id, pitanje_id).
     */
    private void syncAnswers(AttemptEntity e, List<SubmittedAnswer> answers) {
        Map<UUID, AttemptAnswerEntity> existing = new HashMap<>();
        for (AttemptAnswerEntity ae : e.getAnswers()) existing.put(ae.getQuestionId(), ae);

        List<AttemptAnswerEntity> synced = new ArrayList<>();
        int i = 0;
        for (SubmittedAnswer a : answers) {
            AttemptAnswerEntity ae = existing.remove(a.getQuestionId());
            if (ae == null) {
                ae = new AttemptAnswerEntity();
                ae.setId(UUID.randomUUID());
                ae.setAttempt(e);
                ae.setQuestionId(a.getQuestionId());
            }
            ae.setOrderIndex(i++);
            ae.setSubmittedAt(a.getSubmittedAt());
            ae.setCorrect(a.isCorrect());
            ae.setTimeOut(a.isTimeOut());
            ae.setEarnedPoints(a.getEarnedPts());
            ae.getSelectedOptionIds().clear();
            if (a.getSelectedOptionIds() != null) ae.getSelectedOptionIds().addAll(a.getSelectedOptionIds());
            synced.add(ae);
        }
        e.getAnswers().removeIf(ae -> !synced.contains(ae));
        for (AttemptAnswerEntity ae : synced) {
            if (!e.getAnswers().contains(ae)) e.getAnswers().add(ae);
        }
        e.getAnswers().sort((x, y) -> Integer.compare(x.getOrderIndex(), y.getOrderIndex()));
    }

    @Override
    public Optional<QuizAttempt> findById(UUID id) {
        return jpa.findById(id).map(JpaAttemptRepository::toModel);
    }

    @Override
    public List<QuizAttempt> findAll() {
        return jpa.findAll().stream().map(JpaAttemptRepository::toModel).toList();
    }

    @Override
    public List<QuizAttempt> findByUserId(UUID userId) {
        return jpa.findByUserIdOrderByStartedAtDesc(userId).stream().map(JpaAttemptRepository::toModel).toList();
    }

    @Override
    public List<QuizAttempt> findByQuizId(UUID quizId) {
        return jpa.findByQuizIdOrderByStartedAtDesc(quizId).stream().map(JpaAttemptRepository::toModel).toList();
    }

    @Override
    public List<QuizAttempt> findByUserIdAndQuizId(UUID userId, UUID quizId) {
        return jpa.findByUserIdAndQuizIdOrderByStartedAtDesc(userId, quizId).stream()
                .map(JpaAttemptRepository::toModel).toList();
    }

    @Override
    public boolean existsById(UUID id) {
        return jpa.existsById(id);
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    static List<SubmittedAnswer> toAnswers(AttemptEntity e) {
        List<SubmittedAnswer> answers = new ArrayList<>();
        for (AttemptAnswerEntity ae : e.getAnswers()) {
            answers.add(new SubmittedAnswer(
                    ae.getQuestionId(),
                    new ArrayList<>(ae.getSelectedOptionIds()),
                    ae.getSubmittedAt(),
                    ae.isCorrect(),
                    ae.isTimeOut(),
                    ae.getEarnedPoints()));
        }
        return answers;
    }

    private static QuizAttempt toModel(AttemptEntity e) {
        return new QuizAttempt(
                e.getId(),
                e.getQuizId(),
                e.getUserId(),
                e.getStatus(),
                e.getStartedAt(),
                e.getCompletedAt(),
                e.getCurrentQuestionStartedAt(),
                e.getCurrentQuestionIndex(),
                e.getScore(),
                toAnswers(e));
    }
}
