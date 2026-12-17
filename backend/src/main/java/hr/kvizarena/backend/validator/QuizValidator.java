package hr.kvizarena.backend.validator;

import hr.kvizarena.backend.dto.req.AnswerOptionRequest;
import hr.kvizarena.backend.dto.req.QuestionRequest;
import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.exception.BadRequestException;
import hr.kvizarena.backend.exception.ForbiddenException;
import hr.kvizarena.backend.model.Quiz;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class QuizValidator {
    public void validateQuestion(QuestionRequest question){
        long correctCount = question.options().stream().filter(
                option->Boolean.TRUE.equals(option.correct())
        ).count();

        switch (question.type()){
            case SINGLE_CHOICE -> {
                if (correctCount!=1)
                    throw new BadRequestException("Pitanja s jednim točnim odgovorom moraju imati samo jedan točan odgovor.");
            }
            case MULTIPLE_CHOICE -> {
                if (correctCount<2)
                    throw new BadRequestException("Pitanja s višestrukim odgovorima moraju imati barem dva točna odgovora.");
            }
            case TRUE_FALSE -> {
                if (question.options().size()!=2)
                    throw new BadRequestException("Pitanja T/N moraju imati dva odabira.");
                if (correctCount!=1)
                    throw new BadRequestException("Pitanja T/N imaju 1 točan odgovor.");
            }
        }

        validateNoDuplicates(question);
    }

    private void validateNoDuplicates(QuestionRequest question){
        Set<String> uniqueOpt = new HashSet<>();
        for(AnswerOptionRequest option : question.options()) {
            String txt = option.text().trim().toLowerCase(Locale.ROOT);
            if(!uniqueOpt.add(txt))
                throw new BadRequestException("Pitanje sadrži višestruko ponavljanje jednog odgovora.");
        }
    }

    public void validateQuiz(QuizRequest request) {
        for(QuestionRequest question: request.questions()){
            validateQuestion(question);
        }
    }

    public void validateLoggedIn(UUID userId){
        if (userId == null)
            throw new ForbiddenException("Prijava je obavezna.");
    }
    public void validateOwnership(Quiz quiz, UUID userId){
        if (userId == null || !userId.equals(quiz.getOwnerId()))
            throw new ForbiddenException("Nemate vlasništvo nad ovim kvizom.");
    }

    public void validateAccess(Quiz quiz, UUID userId){
        if (!quiz.isPublic())
            validateOwnership(quiz,userId);
    }
}
