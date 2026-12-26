package hr.kvizarena.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 1.3.2 (R3): API ne smije otkriti točne odgovore prije predaje.
 * Provjerava rješavanje kviza i dvoboj. Live igra (1.5) još ne postoji na backendu,
 * pa njezin test treba dodati kad se napravi.
 */
// test provjerava stanje kad je X-User-Id isključen, kao nakon prelaska frontenda na token
@SpringBootTest(properties = "kvizarena.auth.dozvoli-x-user-id=false")
@AutoConfigureMockMvc
@Transactional
class CorrectAnswersHiddenTest extends ApiTestSupport {

    private static void assertNoCorrectAnswers(String what, String body) {
        String lower = body.toLowerCase();
        assertFalse(lower.contains("\"correct"), what + " otkriva točne odgovore: " + body);
        assertFalse(lower.contains("tocn"), what + " otkriva točne odgovore: " + body);
    }

    @Test
    void rjesavanjeKvizaNeOtkrivaTocneOdgovore() throws Exception {
        String token = register(uniqueName("skriveno"));

        Res quiz = get("/api/quizzes/" + QUIZ, token);
        assertEquals(200, quiz.status());
        assertNoCorrectAnswers("GET /api/quizzes/{id}", quiz.body());

        Res start = post("/api/quizzes/" + QUIZ + "/attempts", token, null);
        assertEquals(201, start.status());
        assertNoCorrectAnswers("početak pokušaja", start.body());
        String attemptId = start.node().get("attemptId").asString();

        Res again = get("/api/attempts/" + attemptId, token);
        assertNoCorrectAnswers("GET /api/attempts/{id}", again.body());

        Res early = get("/api/attempts/" + attemptId + "/result", token);
        assertEquals(409, early.status(), "rezultat se ne smije vidjeti dok pokušaj traje");

        // svaki odgovor, i krivi, vraća samo sljedeće pitanje bez točnih odgovora
        JsonNode view = start.node();
        while ("IN_PROGRESS".equals(view.get("status").asString())) {
            String qid = view.get("currentQuestion").get("id").asString();
            Res r = post("/api/attempts/" + attemptId + "/answers", token,
                    Map.of("questionId", qid, "selectedOptionIds", List.of()));
            assertEquals(200, r.status(), r.body());
            assertNoCorrectAnswers("predaja odgovora", r.body());
            view = r.node();
        }

        Res result = get("/api/attempts/" + attemptId + "/result", token);
        assertEquals(200, result.status());
        assertTrue(result.body().contains("correctOptionIds"), "nakon predaje rezultat smije sadržavati točne odgovore");
    }

    @Test
    void dvobojNeOtkrivaTocneOdgovore() throws Exception {
        String a = register(uniqueName("izaziva"));
        String bName = uniqueName("protivn");
        String b = register(bName);

        Res duel = post("/api/duels", a, Map.of("quizId", QUIZ, "opponent", bName));
        assertEquals(201, duel.status(), duel.body());
        assertNoCorrectAnswers("POST /api/duels", duel.body());
        String code = duel.node().get("code").asString();

        assertNoCorrectAnswers("GET /api/duels/{code}", get("/api/duels/" + code, b).body());
        Res play = post("/api/duels/" + code + "/play", b, null);
        assertEquals(200, play.status(), play.body());
        assertNoCorrectAnswers("POST /api/duels/{code}/play", play.body());
    }

    @Test
    void tudjiPokusajNijeDostupan() throws Exception {
        String a = register(uniqueName("vlasnik"));
        String b = register(uniqueName("drugi"));
        String attemptId = post("/api/quizzes/" + QUIZ + "/attempts", a, null).node().get("attemptId").asString();

        assertEquals(404, get("/api/attempts/" + attemptId, b).status());
        assertEquals(404, get("/api/attempts/" + attemptId + "/result", b).status());
    }

    @Test
    void lazniXUserIdSeNePrihvaca() throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/quizzes/" + QUIZ + "/attempts")
                .header("X-User-Id", "00000000-0000-0000-0000-000000000000");
        assertEquals(401, call(req, null, null).status());
    }
}
