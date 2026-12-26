package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.auth.CurrentUser;
import hr.kvizarena.backend.dto.req.CreateTournamentRequest;
import hr.kvizarena.backend.dto.res.TournamentResponse;
import hr.kvizarena.backend.service.TournamentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static hr.kvizarena.backend.controller.AttemptController.requireUser;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TournamentResponse create(@CurrentUser UUID userId, @Valid @RequestBody CreateTournamentRequest req) {
        return tournamentService.create(requireUser(userId), req);
    }

    @GetMapping
    public List<TournamentResponse> list() {
        return tournamentService.list();
    }

    @GetMapping("/{code}")
    public TournamentResponse get(@PathVariable String code) {
        return tournamentService.get(code);
    }

    @PostMapping("/{code}/join")
    public TournamentResponse join(@PathVariable String code, @CurrentUser UUID userId) {
        return tournamentService.join(code, requireUser(userId));
    }

    @PostMapping("/{code}/leave")
    public TournamentResponse leave(@PathVariable String code, @CurrentUser UUID userId) {
        return tournamentService.leave(code, requireUser(userId));
    }
}
