package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.OptionEntity;
import hr.kvizarena.backend.entity.QuestionEntity;
import hr.kvizarena.backend.entity.QuizEntity;
import hr.kvizarena.backend.model.AnswerOption;
import hr.kvizarena.backend.model.Question;
import hr.kvizarena.backend.model.Quiz;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Primary
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JpaQuizRepository implements QuizRepository {

    private final QuizJpaRepository jpa;

    @Override
    @Transactional
    public Quiz save(Quiz quiz) {
        QuizEntity e = jpa.findById(quiz.getId()).orElseGet(QuizEntity::new);
        e.setId(quiz.getId());
        e.setOwnerId(quiz.getOwnerId());
        e.setTitle(quiz.getTitle());
        e.setDescription(quiz.getDescription());
        e.setPublicQuiz(quiz.isPublic());
        e.setCreatedAt(quiz.getCreatedAt());
        e.setUpdatedAt(quiz.getUpdatedAt());

        e.getQuestions().clear();
        int qi = 0;
        for (Question q : quiz.getQuestions()) {
            QuestionEntity qe = new QuestionEntity();
            qe.setId(q.getId());
            qe.setQuiz(e);
            qe.setText(q.getText());
            qe.setType(q.getType());
            qe.setTimeLimitSeconds(q.getTimeLimitSeconds());
            qe.setPoints(q.getPts());
            qe.setOrderIndex(qi++);
            int oi = 0;
            for (AnswerOption o : q.getOptions()) {
                OptionEntity oe = new OptionEntity();
                oe.setId(o.getId());
                oe.setQuestion(qe);
                oe.setText(o.getText());
                oe.setCorrect(o.isCorrect());
                oe.setOrderIndex(oi++);
                qe.getOptions().add(oe);
            }
            e.getQuestions().add(qe);
        }
        return toModel(jpa.save(e));
    }

    @Override
    public Optional<Quiz> findById(UUID id) {
        return jpa.findById(id).map(this::toModel);
    }

    @Override
    public List<Quiz> findAll() {
        return jpa.findAll().stream().map(this::toModel).toList();
    }

    @Override
    public List<Quiz> findAllPublic() {
        return jpa.findAllPublic().stream().map(this::toModel).toList();
    }

    @Override
    public List<Quiz> findByOwnerId(UUID ownerId) {
        return jpa.findByOwnerId(ownerId).stream().map(this::toModel).toList();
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

    private Quiz toModel(QuizEntity e) {
        Quiz quiz = new Quiz();
        quiz.setId(e.getId());
        quiz.setOwnerId(e.getOwnerId());
        quiz.setTitle(e.getTitle());
        quiz.setDescription(e.getDescription());
        quiz.setPublic(e.isPublicQuiz());
        quiz.setCreatedAt(e.getCreatedAt());
        quiz.setUpdatedAt(e.getUpdatedAt());
        List<Question> questions = new ArrayList<>();
        for (QuestionEntity qe : e.getQuestions()) {
            Question q = new Question();
            q.setId(qe.getId());
            q.setText(qe.getText());
            q.setType(qe.getType());
            q.setTimeLimitSeconds(qe.getTimeLimitSeconds());
            q.setPts(qe.getPoints());
            List<AnswerOption> options = new ArrayList<>();
            for (OptionEntity oe : qe.getOptions()) {
                options.add(new AnswerOption(oe.getId(), oe.getText(), oe.isCorrect()));
            }
            q.setOptions(options);
            questions.add(q);
        }
        quiz.setQuestions(questions);
        return quiz;
    }
}