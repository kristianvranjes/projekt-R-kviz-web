package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.auth.CurrentUser;
import hr.kvizarena.backend.dto.req.SubmitAnswerRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.QuizResultResponse;
import hr.kvizarena.backend.exception.UnauthorizedException;
import hr.kvizarena.backend.service.AttemptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    static UUID requireUser(UUID userId) {
        if (userId == null) throw new UnauthorizedException("Prijava je obavezna.");
        return userId;
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResponse start(@PathVariable UUID id, @CurrentUser UUID userId) {
        return attemptService.startAttempt(id, requireUser(userId));
    }

    @GetMapping("/attempts/mine")
    public List<QuizResultResponse> mine(@CurrentUser UUID userId) {
        return attemptService.getMyResults(requireUser(userId));
    }

    @GetMapping("/attempts/{id}")
    public AttemptResponse get(@PathVariable UUID id, @CurrentUser UUID userId) {
        return attemptService.getAttempt(id, requireUser(userId));
    }

    @PostMapping("/attempts/{id}/answers")
    public AttemptResponse answer(@PathVariable UUID id, @CurrentUser UUID userId,
                                  @Valid @RequestBody SubmitAnswerRequest req) {
        return attemptService.submitAnswer(id, requireUser(userId), req);
    }

    @GetMapping("/attempts/{id}/result")
    public QuizResultResponse result(@PathVariable UUID id, @CurrentUser UUID userId) {
        return attemptService.getResult(id, requireUser(userId));
    }
}
