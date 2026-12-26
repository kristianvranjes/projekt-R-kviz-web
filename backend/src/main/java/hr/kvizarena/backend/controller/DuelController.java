package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.auth.CurrentUser;
import hr.kvizarena.backend.dto.req.CreateDuelRequest;
import hr.kvizarena.backend.dto.res.AttemptResponse;
import hr.kvizarena.backend.dto.res.DuelResponse;
import hr.kvizarena.backend.dto.res.HeadToHeadResponse;
import hr.kvizarena.backend.dto.res.LeaderboardEntryResponse;
import hr.kvizarena.backend.service.DuelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static hr.kvizarena.backend.controller.AttemptController.requireUser;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DuelController {

    private final DuelService duelService;

    @PostMapping("/duels")
    @ResponseStatus(HttpStatus.CREATED)
    public DuelResponse create(@CurrentUser UUID userId, @Valid @RequestBody CreateDuelRequest req) {
        return duelService.create(requireUser(userId), req);
    }

    @GetMapping("/duels/mine")
    public List<DuelResponse> mine(@CurrentUser UUID userId) {
        return duelService.mine(requireUser(userId));
    }

    @GetMapping("/duels/head-to-head/{username}")
    public HeadToHeadResponse headToHead(@PathVariable String username, @CurrentUser UUID userId) {
        return duelService.headToHead(requireUser(userId), username);
    }

    @GetMapping("/duels/{code}")
    public DuelResponse get(@PathVariable String code, @CurrentUser UUID userId) {
        return duelService.get(code, userId);
    }

    @PostMapping("/duels/{code}/accept")
    public DuelResponse accept(@PathVariable String code, @CurrentUser UUID userId) {
        return duelService.accept(code, requireUser(userId));
    }

    @PostMapping("/duels/{code}/play")
    public AttemptResponse play(@PathVariable String code, @CurrentUser UUID userId) {
        return duelService.play(code, requireUser(userId));
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntryResponse> leaderboard(@RequestParam(defaultValue = "50") int limit) {
        return duelService.leaderboard(limit);
    }
}
