package hr.kvizarena.backend.mapper;

import hr.kvizarena.backend.dto.res.*;
import hr.kvizarena.backend.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// pretvara pokušaje i rezultate u response objekte
@Component
@RequiredArgsConstructor
public class AttemptMapper {
    private final QuizMapper quizMapper;

    public AttemptResponse toAttemptResponse(QuizAttempt attempt, Quiz quiz) {
        int index = attempt.getCurrentQuestionIndex();
        QuestionResponse currentQuestion = null;
        Instant questionDeadline = null;

        // trenutno pitanje šaljemo samo dok pokušaj traje (bez točnih odgovora)
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS && index < quiz.getQuestions().size()) {
            Question question = quiz.getQuestions().get(index);
            currentQuestion = quizMapper.toQuestionResponse(question);
            questionDeadline = attempt.getCurrentQuestionStartedAt().plusSeconds(question.getTimeLimitSeconds());
        }

        return new AttemptResponse(
                attempt.getId(),
                attempt.getQuizId(),
                attempt.getStatus(),
                index,
                quiz.getQuestions().size(),
                attempt.getStartedAt(),
                questionDeadline,
                Instant.now(), // frontend po ovome usklađuje svoj timer sa serverom
                currentQuestion
        );
    }

    private Question findQuestion(Quiz quiz, UUID questionId) {
        for (Question question : quiz.getQuestions()) {
            if (question.getId().equals(questionId))
                return question;
        }
        return null;
    }

    public SubmittedAnswerResponse toSubmittedAnswerResponse(SubmittedAnswer answer, Question question) {
        List<UUID> correctOptionIds = new ArrayList<>();
        for (AnswerOption option : question.getOptions()) {
            if (option.isCorrect())
                correctOptionIds.add(option.getId());
        }

        return new SubmittedAnswerResponse(
                question.getId(),
                question.getText(),
                question.getOptions().stream().map(quizMapper::toAnswerOptionResponse).toList(),
                answer.getSelectedOptionIds(),
                correctOptionIds,
                answer.isCorrect(),
                answer.isTimeOut(),
                answer.getEarnedPts(),
                question.getPts(),
                answer.getSubmittedAt()
        );
    }

    // quiz je null ako je kviz obrisan. Tada (i za pitanja promijenjena uređivanjem kviza)
    // nema pregleda po pitanjima, ali bodovi i postotak ostaju jer su spremljeni u rezultatu.
    public QuizResultResponse toResultResponse(QuizResult result, Quiz quiz) {
        List<SubmittedAnswerResponse> answers = new ArrayList<>();
        if (quiz != null) {
            for (SubmittedAnswer answer : result.getAnswers()) {
                Question question = findQuestion(quiz, answer.getQuestionId());
                if (question != null)
                    answers.add(toSubmittedAnswerResponse(answer, question));
            }
        }

        return new QuizResultResponse(
                result.getAttemptId(),
                result.getQuizId(),
                result.getUserId(),
                result.getTotalQn(),
                result.getCorrectAnswers(),
                result.getIncorrectAnswers(),
                result.getUnansweredQn(),
                result.getScore(),
                result.getMaxScore(),
                result.getPercentage(),
                result.getDurationSeconds(),
                result.getCompletedAt(),
                answers
        );
    }
}
