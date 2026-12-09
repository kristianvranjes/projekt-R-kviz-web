package hr.kvizarena.backend;

import hr.kvizarena.backend.dto.req.AnswerOptionRequest;
import hr.kvizarena.backend.dto.req.QuestionRequest;
import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.exception.BadRequestException;
import hr.kvizarena.backend.exception.ForbiddenException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.mapper.QuizMapper;
import hr.kvizarena.backend.model.QuestionType;
import hr.kvizarena.backend.repository.memory.InMemoQuizRepository;
import hr.kvizarena.backend.service.QuizService;
import hr.kvizarena.backend.validator.QuizValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class QuizServiceTest {
    private QuizService quizService;
    private UUID ownerId;
    private UUID otherUserId;

    @BeforeEach
    void setup(){
        quizService = new QuizService(
                new InMemoQuizRepository(),
                new QuizMapper(),
                new QuizValidator()
        );

        ownerId = UUID.randomUUID();
        otherUserId = UUID.randomUUID();
    }

    private QuizRequest createValidRequest(boolean isPublic){
        return new QuizRequest(
                "Test",
                "test",
                isPublic,
                List.of(
                        new QuestionRequest(
                                "pitanje",
                                QuestionType.TRUE_FALSE,
                                5,
                                1,
                                List.of(
                                        new AnswerOptionRequest("Točno", true),
                                        new AnswerOptionRequest("Netočno", false)
                                )
                        )
                )
        );
    }

    @Test
    void canCreateQuiz(){
        QuizEditorResponse response = quizService.createQuiz(ownerId, createValidRequest(true));
        assertNotNull(response.id());
        assertEquals("Test", response.title());
        assertEquals(1, response.questions().size());
    }

    @Test
    void canReturnPublicQuiz(){
        var temp = quizService.createQuiz(ownerId, createValidRequest(true));
        var res = quizService.getQuiz(temp.id(), otherUserId);
        assertEquals(temp.id(), res.id());
    }

    @Test
    void limitPrivateQuizAccess(){
        var temp = quizService.createQuiz(ownerId, createValidRequest(false));
        assertThrows(ForbiddenException.class, () -> quizService.getQuiz(temp.id(), otherUserId));
    }

    @Test
    void limitEditByNonOwner(){
        var temp = quizService.createQuiz(ownerId, createValidRequest(true));
        assertThrows(ForbiddenException.class,
                () -> quizService.updateQuiz(temp.id(), otherUserId, createValidRequest(true)));
    }

    @Test
    void limitEditorByNonOwner(){
        var temp = quizService.createQuiz(ownerId, createValidRequest(true));
        assertThrows(ForbiddenException.class,
                () -> quizService.getQuizEdit(temp.id(), otherUserId));
    }

    @Test
    void canUpdateQuiz(){
        var temp = quizService.createQuiz(ownerId, createValidRequest(true));
        QuizRequest og = createValidRequest(true);
        QuizRequest updatedReq = new QuizRequest(
                "Updated",
                og.description(),
                og.isPublic(),
                og.questions()
        );
        var updated = quizService.updateQuiz(temp.id(), ownerId, updatedReq);
        assertEquals(temp.id(), updated.id());
        assertEquals("Updated", updated.title());
    }

    @Test
    void canDeleteQuiz() {
        var temp = quizService.createQuiz(ownerId, createValidRequest(true));
        quizService.deleteQuiz(temp.id(), ownerId);
        assertThrows(NotFoundException.class,
                () -> quizService.getQuiz(temp.id(), ownerId));
    }

    @Test
    void rejectInvalidSingleChoiceQn() {
        QuizRequest invalidReq = new QuizRequest(
                "Invalid",
                null,
                true,
                List.of(new QuestionRequest(
                        "Test",
                        QuestionType.SINGLE_CHOICE,
                        30,
                        100,
                        List.of(new AnswerOptionRequest("A", true),
                                new AnswerOptionRequest("B", true))
                ))
        );
        assertThrows(BadRequestException.class,
                () -> quizService.createQuiz(ownerId, invalidReq));
    }

    @Test
    void returnOnlyPublic(){
        quizService.createQuiz(ownerId, createValidRequest(true));
        quizService.createQuiz(ownerId, createValidRequest(false));
        assertEquals(1, quizService.getPublicQuizzes().size());
    }

}
