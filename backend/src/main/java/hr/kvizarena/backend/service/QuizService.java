package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.AnswerOptionRequest;
import hr.kvizarena.backend.dto.req.QuestionRequest;
import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.dto.res.QuizResponse;
import hr.kvizarena.backend.dto.res.QuizSummaryResponse;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.mapper.QuizMapper;
import hr.kvizarena.backend.model.AnswerOption;
import hr.kvizarena.backend.model.Question;
import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.repository.QuizRepository;
import hr.kvizarena.backend.validator.QuizValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuizService {
    private final QuizRepository quizRepo;
    private final QuizMapper quizMapper;
    private final QuizValidator quizValidator;

    private Quiz findQuizById(UUID quizId) {
        return quizRepo.findById(quizId).orElseThrow(
                () -> new NotFoundException("Kviz nije pronađen: " + quizId)
        );
    }

    private List<AnswerOption> createAnswerOptions(List<AnswerOptionRequest> requests){
        List<AnswerOption> options = new ArrayList<>();
        for (AnswerOptionRequest req: requests){
            AnswerOption opt = new AnswerOption();
            opt.setId(UUID.randomUUID());
            opt.setText(req.text().trim());
            opt.setCorrect(req.correct());
            options.add(opt);
        }
        return options;
    }

    private List<Question> createQuestions(List<QuestionRequest> requests){
        List<Question> questions = new ArrayList<>();
        for (QuestionRequest req : requests){
            Question qn = new Question();
            qn.setId(UUID.randomUUID());
            qn.setText(req.text().trim());
            qn.setType(req.type());
            qn.setTimeLimitSeconds(req.timeLimitSeconds());
            qn.setPts(req.points());
            qn.setOptions(createAnswerOptions(req.options()));
            questions.add(qn);
        }
        return questions;
    }

    public QuizEditorResponse createQuiz(UUID ownerId, QuizRequest req){
        quizValidator.validateLoggedIn(ownerId);
        quizValidator.validateQuiz(req);
        Instant now = Instant.now();
        Quiz quiz = new Quiz();
        quiz.setId(UUID.randomUUID());
        quiz.setOwnerId(ownerId);
        quiz.setTitle(req.title().trim());
        quiz.setDescription(req.description());
        quiz.setPublic(req.isPublic());
        quiz.setCreatedAt(now);
        quiz.setUpdatedAt(now);
        quiz.setQuestions(createQuestions(req.questions()));

        Quiz savedQuiz = quizRepo.save(quiz);
        return quizMapper.toEditorResponse(savedQuiz);
    }

    public QuizResponse getQuiz(UUID quizId, UUID userId) {
        Quiz quiz = findQuizById(quizId);
        quizValidator.validateAccess(quiz, userId);
        return quizMapper.toQuizResponse(quiz);
    }

    public QuizEditorResponse getQuizEdit(UUID quizId, UUID userId){
        Quiz quiz = findQuizById(quizId);
        quizValidator.validateOwnership(quiz, userId);
        return quizMapper.toEditorResponse(quiz);
    }

    public List<QuizSummaryResponse> getPublicQuizzes() {
        return quizRepo.findAllPublic().stream().sorted(
                Comparator.comparing(Quiz::getCreatedAt).reversed()).map(quizMapper::toSummaryResponse).toList();
    }

    public List<QuizSummaryResponse> getUserQuizzes(UUID userId) {
        quizValidator.validateLoggedIn(userId);
        return quizRepo.findByOwnerId(userId).stream().sorted(
                Comparator.comparing(Quiz::getCreatedAt).reversed()
        ).map(quizMapper::toSummaryResponse).toList();
    }

    public synchronized QuizEditorResponse updateQuiz(UUID quizId, UUID userId, QuizRequest req){
        Quiz existingQuiz = findQuizById(quizId);
        quizValidator.validateOwnership(existingQuiz, userId);
        quizValidator.validateQuiz(req);
        Quiz updatedQuiz = new Quiz();
        updatedQuiz.setId(existingQuiz.getId());
        updatedQuiz.setOwnerId(existingQuiz.getOwnerId());
        updatedQuiz.setCreatedAt(existingQuiz.getCreatedAt());
        updatedQuiz.setTitle(req.title().trim());
        updatedQuiz.setDescription(req.description());
        updatedQuiz.setPublic(req.isPublic());
        updatedQuiz.setUpdatedAt(Instant.now());
        updatedQuiz.setQuestions(createQuestions(req.questions()));
        Quiz savedQuiz = quizRepo.save(updatedQuiz);
        return quizMapper.toEditorResponse(savedQuiz);
    }

    public synchronized void deleteQuiz(UUID quizId, UUID userId){
        Quiz quiz = findQuizById(quizId);
        quizValidator.validateOwnership(quiz, userId);
        quizRepo.deleteById(quizId);
    }

    public Quiz getQuizToPlay(UUID quizId, UUID userId) {
        Quiz quiz = findQuizById(quizId);
        quizValidator.validateAccess(quiz, userId);
        return quiz;
    }
}
