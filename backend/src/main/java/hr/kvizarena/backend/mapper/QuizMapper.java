package hr.kvizarena.backend.mapper;

import hr.kvizarena.backend.dto.res.*;
import hr.kvizarena.backend.model.AnswerOption;
import hr.kvizarena.backend.model.Question;
import hr.kvizarena.backend.model.Quiz;
import org.springframework.stereotype.Component;

// klasa koja formira response obrazce za koristenje u servisima

@Component
public class QuizMapper {
    public AnswerOptionResponse toAnswerOptionResponse(AnswerOption option){
        return new AnswerOptionResponse(option.getId(), option.getText());
    }

    public QuestionResponse toQuestionResponse(Question question){
        return new QuestionResponse(
                question.getId(),
                question.getText(),
                question.getType(),
                question.getTimeLimitSeconds(),
                question.getPts(),
                question.getOptions().stream().map(this::toAnswerOptionResponse).toList()
        );
    }

    public QuizResponse toQuizResponse(Quiz quiz) {
        return new QuizResponse(
                quiz.getId(),
                quiz.getOwnerId(),
                quiz.getTitle(),
                quiz.getDescription(),
                quiz.isPublic(),
                quiz.getCreatedAt(),
                quiz.getUpdatedAt(),
                quiz.getQuestions().stream().map(this::toQuestionResponse).toList()
        );
    }

    public QuizSummaryResponse toSummaryResponse(Quiz quiz){
        return new QuizSummaryResponse(
                quiz.getId(),
                quiz.getTitle(),
                quiz.getDescription(),
                quiz.isPublic(),
                quiz.getQuestions().size(),
                quiz.getCreatedAt()
        );
    }

    public AnswerOptionEditorResponse toAnswerOptionEditorResponse(AnswerOption option){
        return new AnswerOptionEditorResponse(
                option.getId(),
                option.getText(),
                option.isCorrect()
        );
    }

    public QuestionEditorResponse toQuestionEditorResponse(Question question) {
        return new QuestionEditorResponse(
                question.getId(),
                question.getText(),
                question.getType(),
                question.getTimeLimitSeconds(),
                question.getPts(),
                question.getOptions().stream().map(this::toAnswerOptionEditorResponse).toList()
        );
    }

    public QuizEditorResponse toEditorResponse(Quiz quiz) {
        return new QuizEditorResponse(
                quiz.getId(),
                quiz.getTitle(),
                quiz.getDescription(),
                quiz.isPublic(),
                quiz.getQuestions().stream().map(this::toQuestionEditorResponse).toList()
        );
    }
}
