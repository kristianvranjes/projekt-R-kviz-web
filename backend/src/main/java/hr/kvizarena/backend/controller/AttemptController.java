package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.dto.req.SubmitAnswerRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.QuizResultResponse;
import hr.kvizarena.backend.service.AttemptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Rute za rješavanje kviza (pokušaje) i rezultate.
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttemptController {
    private final AttemptService attemptService;

    // započni novo rješavanje kviza
    @PostMapping("/quizzes/{quizId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResponse startAttempt(@PathVariable UUID quizId,
                                        @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return attemptService.startAttempt(quizId, userId);
    }

    // povijest: svi završeni pokušaji prijavljenog korisnika
    @GetMapping("/attempts/mine")
    public List<QuizResultResponse> getMyResults(@RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return attemptService.getMyResults(userId);
    }

    // trenutno stanje pokušaja (koristi se za nastavak nakon osvježavanja stranice)
    @GetMapping("/attempts/{id}")
    public AttemptResponse getAttempt(@PathVariable UUID id,
                                      @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return attemptService.getAttempt(id, userId);
    }

    // predaja odgovora na trenutno pitanje
    @PostMapping("/attempts/{id}/answers")
    public AttemptResponse submitAnswer(@PathVariable UUID id,
                                        @RequestHeader(value = "X-User-Id", required = false) UUID userId,
                                        @Valid @RequestBody SubmitAnswerRequest request) {
        return attemptService.submitAnswer(id, userId, request);
    }

    @GetMapping("/attempts/{id}/result")
    public QuizResultResponse getResult(@PathVariable UUID id,
                                        @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return attemptService.getResult(id, userId);
    }
}
