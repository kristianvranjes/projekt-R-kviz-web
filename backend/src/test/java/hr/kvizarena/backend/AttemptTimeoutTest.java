package hr.kvizarena.backend;

import hr.kvizarena.backend.repository.AttemptJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AttemptTimeoutTest extends ApiTestSupport {

    @Autowired AttemptJpaRepository attemptEntities;

    @Test
    void istekloVrijemeZavrsavaPitanjaBezBodova() throws Exception {
        String token = register(uniqueName("odsutan"));
        String id = post("/api/quizzes/" + QUIZ + "/attempts", token, null).node().get("attemptId").asString();

        // igrač je zatvorio stranicu prije sat vremena
        var e = attemptEntities.findById(UUID.fromString(id)).orElseThrow();
        e.setStartedAt(Instant.now().minusSeconds(3600));
        e.setCurrentQuestionStartedAt(Instant.now().minusSeconds(3600));
        attemptEntities.saveAndFlush(e);

        JsonNode view = get("/api/attempts/" + id, token).node();
        assertEquals("COMPLETED", view.get("status").asString());

        JsonNode result = get("/api/attempts/" + id + "/result", token).node();
        assertEquals(0, result.get("score").asInt());
        assertEquals(3, result.get("unansweredQn").asInt());
        for (JsonNode a : result.get("answers")) assertTrue(a.get("timedOut").asBoolean());
        assertEquals(1, get("/api/attempts/mine", token).node().size());
    }
}
