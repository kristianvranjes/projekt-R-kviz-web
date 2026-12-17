package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.dto.req.QuizRequest;
import hr.kvizarena.backend.dto.res.QuizEditorResponse;
import hr.kvizarena.backend.dto.res.QuizResponse;
import hr.kvizarena.backend.dto.res.QuizSummaryResponse;
import hr.kvizarena.backend.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Rute za kvizove. Korisnik dolazi u zaglavlju X-User-Id (postavlja ga frontend) dok ne napravimo pravu prijavu.
@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService quizService;

    // svi javni kvizovi
    @GetMapping
    public List<QuizSummaryResponse> getPublicQuizzes() {
        return quizService.getPublicQuizzes();
    }

    // kvizovi prijavljenog korisnika
    @GetMapping("/mine")
    public List<QuizSummaryResponse> getMyQuizzes(@RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return quizService.getUserQuizzes(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizEditorResponse createQuiz(@RequestHeader(value = "X-User-Id", required = false) UUID userId,
                                         @Valid @RequestBody QuizRequest request) {
        return quizService.createQuiz(userId, request);
    }

    // kviz za rješavanje: bez točnih odgovora
    @GetMapping("/{id}")
    public QuizResponse getQuiz(@PathVariable UUID id,
                                @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return quizService.getQuiz(id, userId);
    }

    // kviz za uređivanje: s točnim odgovorima, samo za vlasnika
    @GetMapping("/{id}/edit")
    public QuizEditorResponse getQuizForEdit(@PathVariable UUID id,
                                             @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return quizService.getQuizEdit(id, userId);
    }

    @PutMapping("/{id}")
    public QuizEditorResponse updateQuiz(@PathVariable UUID id,
                                         @RequestHeader(value = "X-User-Id", required = false) UUID userId,
                                         @Valid @RequestBody QuizRequest request) {
        return quizService.updateQuiz(id, userId, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuiz(@PathVariable UUID id,
                           @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        quizService.deleteQuiz(id, userId);
    }
}
