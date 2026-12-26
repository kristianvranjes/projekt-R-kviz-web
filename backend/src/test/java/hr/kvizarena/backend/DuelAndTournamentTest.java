package hr.kvizarena.backend;

import hr.kvizarena.backend.service.DuelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DuelAndTournamentTest extends ApiTestSupport {

    @Autowired JdbcTemplate jdbc;
    @Autowired DuelService duelService;
    @Autowired hr.kvizarena.backend.repository.DuelJpaRepository duels;

    @Test
    void dvobojLinkomEloIMedjusobniRezultati() throws Exception {
        String aName = uniqueName("ivan"), bName = uniqueName("maja");
        String a = register(aName), b = register(bName);

        // izazov bez imena protivnika: prihvaća ga bilo tko s linkom
        String code = post("/api/duels", a, Map.of("quizId", QUIZ)).node().get("code").asString();
        assertEquals("OPEN", get("/api/duels/" + code, null).node().get("status").asString());

        JsonNode end = playToEnd(a, post("/api/duels/" + code + "/play", a, null).node(), true);
        assertEquals("COMPLETED", end.get("status").asString());

        Res mid = get("/api/duels/" + code, a);
        assertTrue(mid.node().get("challengerFinished").asBoolean());
        assertTrue(mid.node().get("challengerScore").isNull(), "bodovi se ne vide dok drugi ne odigra");

        assertEquals("ACCEPTED", post("/api/duels/" + code + "/accept", b, null).node().get("status").asString());
        playToEnd(b, post("/api/duels/" + code + "/play", b, null).node(), false);

        JsonNode done = get("/api/duels/" + code, a).node();
        assertEquals("COMPLETED", done.get("status").asString());
        assertEquals(400, done.get("challengerScore").asInt());
        assertEquals(300, done.get("opponentScore").asInt());
        assertEquals(16, done.get("challengerEloChange").asInt());
        assertEquals(-16, done.get("opponentEloChange").asInt());
        assertEquals(1016, get("/api/auth/me", a).node().get("elo").asInt());
        assertEquals(984, get("/api/auth/me", b).node().get("elo").asInt());

        // treći igrač ne može ući u prihvaćen dvoboj
        assertEquals(409, post("/api/duels/" + code + "/play", register(uniqueName("treci")), null).status());

        JsonNode h2h = get("/api/duels/head-to-head/" + bName, a).node();
        assertEquals(1, h2h.get("wins").asInt());
        assertEquals(0, h2h.get("losses").asInt());
        assertEquals(1, h2h.get("duels").size());
        assertEquals(1, get("/api/duels/head-to-head/" + aName, b).node().get("losses").asInt());

        boolean found = false;
        for (JsonNode row : get("/api/leaderboard?limit=200", null).node()) {
            if (row.get("username").asString().equals(aName)) {
                found = true;
                assertEquals(1, row.get("wins").asInt());
                assertEquals(1, row.get("played").asInt());
            }
        }
        assertTrue(found || get("/api/leaderboard?limit=200", null).node().size() == 200);
    }

    @Test
    void izazovZaDrugogKorisnika() throws Exception {
        String a = register(uniqueName("a")), bName = uniqueName("b");
        register(bName);
        String code = post("/api/duels", a, Map.of("quizId", QUIZ, "opponent", bName)).node().get("code").asString();
        assertEquals(403, post("/api/duels/" + code + "/accept", register(uniqueName("c")), null).status());
        assertEquals(400, post("/api/duels/" + code + "/accept", a, null).status());
        assertEquals(404, post("/api/duels", a, Map.of("quizId", QUIZ, "opponent", uniqueName("nepostoji"))).status());
    }

    @Test
    void istekRokaPonistavaDvoboj() throws Exception {
        String a = register(uniqueName("spori")), b = register(uniqueName("spori2"));
        String code = post("/api/duels", a, Map.of("quizId", QUIZ)).node().get("code").asString();
        post("/api/duels/" + code + "/accept", b, null);
        playToEnd(a, post("/api/duels/" + code + "/play", a, null).node(), true);

        var duel = duels.findByCode(code).orElseThrow();
        duel.setDeadline(java.time.Instant.now().minusSeconds(60));
        duels.saveAndFlush(duel);
        duelService.processOverdue();

        JsonNode d = get("/api/duels/" + code, a).node();
        assertEquals("EXPIRED", d.get("status").asString());
        assertTrue(d.get("challengerEloChange").isNull(), "poništen dvoboj ne mijenja ELO");
        assertEquals(409, post("/api/duels/" + code + "/play", b, null).status());
    }

    @Test
    void turnirZaOsamIgraca() throws Exception {
        Map<String, String> tokens = new HashMap<>(); // korisnicko ime -> token
        List<String> names = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            String n = uniqueName("t" + i);
            names.add(n);
            tokens.put(n, register(n));
        }
        Res created = post("/api/tournaments", tokens.get(names.get(0)),
                Map.of("name", "Testni turnir", "quizId", QUIZ, "size", 8));
        assertEquals(201, created.status(), created.body());
        String code = created.node().get("code").asString();
        assertEquals(400, post("/api/tournaments", tokens.get(names.get(0)),
                Map.of("name", "Krivi", "quizId", QUIZ, "size", 6)).status());

        for (int i = 1; i < 8; i++) {
            Res j = post("/api/tournaments/" + code + "/join", tokens.get(names.get(i)), null);
            assertEquals(200, j.status(), j.body());
        }
        assertEquals(409, post("/api/tournaments/" + code + "/join", register(uniqueName("kasni")), null).status());

        JsonNode t = get("/api/tournaments/" + code, null).node();
        assertEquals("RUNNING", t.get("status").asString());
        assertEquals(7, t.get("matches").size());

        // igra se runda po runda; challenger uvijek pogodi sve, opponent griješi
        for (int round = 1; round <= 3; round++) {
            t = get("/api/tournaments/" + code, null).node();
            for (JsonNode m : t.get("matches")) {
                if (m.get("round").asInt() != round) continue;
                assertEquals("ACCEPTED", m.get("status").asString());
                String duel = m.get("duelCode").asString();
                String p1 = tokens.get(m.get("player1").get("username").asString());
                String p2 = tokens.get(m.get("player2").get("username").asString());
                playToEnd(p1, post("/api/duels/" + duel + "/play", p1, null).node(), true);
                playToEnd(p2, post("/api/duels/" + duel + "/play", p2, null).node(), false);
            }
        }

        t = get("/api/tournaments/" + code, null).node();
        assertEquals("FINISHED", t.get("status").asString());
        JsonNode fin = t.get("matches").get(6);
        assertEquals(fin.get("player1").get("id").asString(), t.get("winner").get("id").asString());
    }
}
