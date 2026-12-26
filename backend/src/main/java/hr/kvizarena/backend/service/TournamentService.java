package hr.kvizarena.backend.service;

import hr.kvizarena.backend.dto.req.CreateTournamentRequest;
import hr.kvizarena.backend.dto.res.TournamentMatchResponse;
import hr.kvizarena.backend.dto.res.TournamentResponse;
import hr.kvizarena.backend.dto.res.UserResponse;
import hr.kvizarena.backend.entity.DuelEntity;
import hr.kvizarena.backend.entity.DuelStatus;
import hr.kvizarena.backend.entity.TournamentEntity;
import hr.kvizarena.backend.entity.TournamentPlayerEntity;
import hr.kvizarena.backend.entity.TournamentStatus;
import hr.kvizarena.backend.exception.BadRequestException;
import hr.kvizarena.backend.exception.ConflictException;
import hr.kvizarena.backend.exception.NotFoundException;
import hr.kvizarena.backend.model.Quiz;
import hr.kvizarena.backend.repository.DuelJpaRepository;
import hr.kvizarena.backend.repository.TournamentJpaRepository;
import hr.kvizarena.backend.repository.TournamentPlayerJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Turnir na ispadanje za 8 ili 16 igrača. Svaka utakmica je dvoboj; pobjednik
 * prolazi u sljedeću rundu. Kod neriješenog ili kad nitko ne odigra prolazi
 * igrač s manjim brojem iz ždrijeba.
 */
@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentJpaRepository tournaments;
    private final TournamentPlayerJpaRepository players;
    private final DuelJpaRepository duels;
    private final QuizService quizService;
    private final QuizSnapshots snapshots;
    private final Users userLookup;

    @Transactional
    public TournamentResponse create(UUID userId, CreateTournamentRequest req) {
        if (req.size() != 8 && req.size() != 16) throw new BadRequestException("Turnir može imati 8 ili 16 igrača.");
        Quiz quiz = quizService.getQuizToPlay(req.quizId(), userId);
        if (quiz.getQuestions().isEmpty()) throw new BadRequestException("Kviz nema pitanja.");

        TournamentEntity t = new TournamentEntity();
        t.setId(UUID.randomUUID());
        t.setCode(Codes.unique(tournaments::existsByCode));
        t.setName(req.name().trim());
        t.setQuizId(quiz.getId());
        t.setQuizTitle(quiz.getTitle());
        t.setContent(snapshots.toJson(quiz));
        t.setOrganizerId(userId);
        t.setSize(req.size());
        t.setRoundHours(req.roundHours() == null ? 48 : req.roundHours());
        t.setStatus(TournamentStatus.REGISTRATION);
        t.setCreatedAt(Instant.now());
        tournaments.save(t);
        addPlayer(t, userId);
        return view(t);
    }

    @Transactional(readOnly = true)
    public List<TournamentResponse> list() {
        return tournaments.findTop50ByStatusInOrderByCreatedAtDesc(
                List.of(TournamentStatus.REGISTRATION, TournamentStatus.RUNNING)).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public TournamentResponse get(String code) {
        return view(byCode(code));
    }

    @Transactional
    public TournamentResponse join(String code, UUID userId) {
        TournamentEntity t = tournaments.lockById(byCode(code).getId()).orElseThrow();
        if (t.getStatus() != TournamentStatus.REGISTRATION) throw new ConflictException("Prijave za turnir su zatvorene.");
        if (players.findByTournamentIdAndUserId(t.getId(), userId).isPresent())
            throw new ConflictException("Već ste prijavljeni na turnir.");
        addPlayer(t, userId);
        if (players.countByTournamentId(t.getId()) == t.getSize()) start(t);
        return view(t);
    }

    @Transactional
    public TournamentResponse leave(String code, UUID userId) {
        TournamentEntity t = tournaments.lockById(byCode(code).getId()).orElseThrow();
        if (t.getStatus() != TournamentStatus.REGISTRATION) throw new ConflictException("Turnir je već počeo.");
        TournamentPlayerEntity p = players.findByTournamentIdAndUserId(t.getId(), userId)
                .orElseThrow(() -> new NotFoundException("Niste prijavljeni na turnir."));
        if (userId.equals(t.getOrganizerId())) {
            t.setStatus(TournamentStatus.CANCELLED);
            t.setFinishedAt(Instant.now());
            tournaments.save(t);
        } else {
            players.delete(p);
        }
        return view(t);
    }

    @EventListener
    public void onDuelDecided(DuelDecidedEvent e) {
        DuelEntity d = duels.findById(e.duelId()).orElseThrow();
        if (d.getTournamentId() == null) return;
        TournamentEntity t = tournaments.lockById(d.getTournamentId()).orElseThrow();
        if (t.getStatus() != TournamentStatus.RUNNING) return;

        UUID advancing = d.getWinnerId() != null ? d.getWinnerId() : betterSeed(t, d.getChallengerId(), d.getOpponentId());
        if (d.getWinnerId() == null && !d.isDraw()) {
            d.setWinnerId(advancing); // nitko nije odigrao: zapiši tko je prošao ždrijebom
            duels.save(d);
        }

        if (d.getRound() == t.rounds()) {
            t.setWinnerId(advancing);
            t.setStatus(TournamentStatus.FINISHED);
            t.setFinishedAt(Instant.now());
            tournaments.save(t);
            return;
        }
        DuelEntity next = duels.findByTournamentIdAndRoundAndPosition(t.getId(), d.getRound() + 1, d.getPosition() / 2)
                .orElseThrow();
        if (d.getPosition() % 2 == 0) next.setChallengerId(advancing);
        else next.setOpponentId(advancing);
        if (next.getChallengerId() != null && next.getOpponentId() != null) openMatch(t, next, Instant.now());
        duels.save(next);
    }

    private void start(TournamentEntity t) {
        List<TournamentPlayerEntity> list = new ArrayList<>(players.findByTournamentIdOrderByJoinedAtAsc(t.getId()));
        Collections.shuffle(list);
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setSeed(i + 1);
            players.save(list.get(i));
        }
        Instant now = Instant.now();
        t.setStatus(TournamentStatus.RUNNING);
        t.setStartedAt(now);
        tournaments.save(t);

        for (int round = 1; round <= t.rounds(); round++) {
            int matches = t.getSize() >> round;
            for (int pos = 0; pos < matches; pos++) {
                DuelEntity d = new DuelEntity();
                d.setId(UUID.randomUUID());
                d.setCode(Codes.unique(duels::existsByCode));
                d.setQuizId(t.getQuizId());
                d.setQuizTitle(t.getQuizTitle());
                d.setContent(t.getContent());
                d.setStatus(DuelStatus.WAITING);
                d.setCreatedAt(now);
                d.setTournamentId(t.getId());
                d.setRound(round);
                d.setPosition(pos);
                if (round == 1) {
                    d.setChallengerId(list.get(2 * pos).getUserId());
                    d.setOpponentId(list.get(2 * pos + 1).getUserId());
                    openMatch(t, d, now);
                }
                duels.save(d);
            }
        }
    }

    private static void openMatch(TournamentEntity t, DuelEntity d, Instant now) {
        d.setStatus(DuelStatus.ACCEPTED);
        d.setAcceptedAt(now);
        d.setDeadline(now.plus(Duration.ofHours(t.getRoundHours())));
    }

    private UUID betterSeed(TournamentEntity t, UUID a, UUID b) {
        int sa = players.findByTournamentIdAndUserId(t.getId(), a).map(TournamentPlayerEntity::getSeed).orElse(Integer.MAX_VALUE);
        int sb = players.findByTournamentIdAndUserId(t.getId(), b).map(TournamentPlayerEntity::getSeed).orElse(Integer.MAX_VALUE);
        return sa <= sb ? a : b;
    }

    private void addPlayer(TournamentEntity t, UUID userId) {
        TournamentPlayerEntity p = new TournamentPlayerEntity();
        p.setTournamentId(t.getId());
        p.setUserId(userId);
        p.setJoinedAt(Instant.now());
        players.saveAndFlush(p);
    }

    private TournamentEntity byCode(String code) {
        return tournaments.findByCode(code).orElseThrow(() -> new NotFoundException("Turnir nije pronađen."));
    }

    private TournamentResponse view(TournamentEntity t) {
        List<TournamentPlayerEntity> ps = players.findByTournamentIdOrderByJoinedAtAsc(t.getId());
        List<DuelEntity> ms = duels.findByTournamentIdOrderByRoundAscPositionAsc(t.getId());

        Set<UUID> ids = new HashSet<>();
        ids.add(t.getOrganizerId());
        ps.forEach(p -> ids.add(p.getUserId()));
        Map<UUID, UserResponse> u = userLookup.byIds(ids);

        List<TournamentMatchResponse> matches = ms.stream().map(d -> new TournamentMatchResponse(
                d.getRound(), d.getPosition(), d.getCode(), d.getStatus(),
                u.get(d.getChallengerId()), u.get(d.getOpponentId()), d.getWinnerId(), d.getDeadline())).toList();

        return new TournamentResponse(t.getId(), t.getCode(), t.getName(), t.getQuizId(), t.getQuizTitle(),
                t.getSize(), t.getRoundHours(), t.getStatus(), u.get(t.getOrganizerId()),
                ps.stream().map(p -> u.get(p.getUserId())).toList(),
                t.rounds(), matches, u.get(t.getWinnerId()),
                t.getCreatedAt(), t.getStartedAt(), t.getFinishedAt());
    }
}
