package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.auth.CurrentUser;
import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.dto.res.QuizResponse;
import hr.kvizarena.backend.dto.res.QuizSummaryResponse;
import hr.kvizarena.backend.exception.UnauthorizedException;
import hr.kvizarena.backend.service.QuizService;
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

    private final QuizService quizService;

    private UUID requireUser(UUID userId) {
        if (userId == null) throw new UnauthorizedException("Prijava je obavezna.");
        return userId;
    }

    @GetMapping
    public List<QuizSummaryResponse> publicQuizzes() {
        return quizService.getPublicQuizzes();
    }

    @GetMapping("/mine")
    public List<QuizSummaryResponse> mine(@CurrentUser UUID userId) {
        return userId == null ? List.of() : quizService.getUserQuizzes(userId);
    }

    @PostMapping
    public ResponseEntity<QuizEditorResponse> create(
            @CurrentUser UUID userId,
            @Valid @RequestBody QuizRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createQuiz(requireUser(userId), req));
    }

    @GetMapping("/{id}")
    public QuizResponse get(@PathVariable UUID id,
                            @CurrentUser UUID userId) {
        return quizService.getQuiz(id, userId);
    }

    @GetMapping("/{id}/edit")
    public QuizEditorResponse edit(@PathVariable UUID id,
                                   @CurrentUser UUID userId) {
        return quizService.getQuizEdit(id, requireUser(userId));
    }

    @PutMapping("/{id}")
    public QuizEditorResponse update(@PathVariable UUID id,
                                     @CurrentUser UUID userId,
                                     @Valid @RequestBody QuizRequest req) {
        return quizService.updateQuiz(id, requireUser(userId), req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id,
                       @CurrentUser UUID userId) {
        quizService.deleteQuiz(id, requireUser(userId));
    }
}