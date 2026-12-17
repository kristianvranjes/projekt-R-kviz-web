package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.dto.res.QuizResponse;
import hr.kvizarena.backend.dto.res.QuizSummaryResponse;
import hr.kvizarena.backend.exception.ForbiddenException;
import hr.kvizarena.backend.service.QuizService;
import hr.kvizarena.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {

    private static final String USER = "X-User-Id";

    private final QuizService quizService;
    private final UserService userService;

    private UUID requireUser(UUID userId) {
        if (userId == null) throw new ForbiddenException("Prijava je obavezna.");
        return userId;
    }

    @GetMapping
    public List<QuizSummaryResponse> publicQuizzes() {
        return quizService.getPublicQuizzes();
    }

    @GetMapping("/mine")
    public List<QuizSummaryResponse> mine(@RequestHeader(value = USER, required = false) UUID userId) {
        return userId == null ? List.of() : quizService.getUserQuizzes(userId);
    }

    @PostMapping
    public ResponseEntity<QuizEditorResponse> create(
            @RequestHeader(value = USER, required = false) UUID userId,
            @Valid @RequestBody QuizRequest req) {
        UUID user = requireUser(userId);
        userService.ensureExists(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createQuiz(user, req));
    }

    @GetMapping("/{id}")
    public QuizResponse get(@PathVariable UUID id,
                            @RequestHeader(value = USER, required = false) UUID userId) {
        return quizService.getQuiz(id, userId);
    }

    @GetMapping("/{id}/edit")
    public QuizEditorResponse edit(@PathVariable UUID id,
                                   @RequestHeader(value = USER, required = false) UUID userId) {
        return quizService.getQuizEdit(id, requireUser(userId));
    }

    @PutMapping("/{id}")
    public QuizEditorResponse update(@PathVariable UUID id,
                                     @RequestHeader(value = USER, required = false) UUID userId,
                                     @Valid @RequestBody QuizRequest req) {
        return quizService.updateQuiz(id, requireUser(userId), req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id,
                       @RequestHeader(value = USER, required = false) UUID userId) {
        quizService.deleteQuiz(id, requireUser(userId));
    }
}