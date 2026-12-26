package hr.kvizarena.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Pomoćne metode za testove koji idu preko HTTP API-ja. Zahtijeva bazu: docker compose up -d db */
abstract class ApiTestSupport {

    // seed kviz iz V4 migracije
    static final String QUIZ = "10000000-0000-0000-0000-000000000001";
    static final Map<String, List<String>> CORRECT = Map.of(
            "20000000-0000-0000-0000-000000000001", List.of("30000000-0000-0000-0000-000000000101"),
            "20000000-0000-0000-0000-000000000002", List.of("30000000-0000-0000-0000-000000000202"),
            "20000000-0000-0000-0000-000000000003", List.of("30000000-0000-0000-0000-000000000301",
                    "30000000-0000-0000-0000-000000000303"));
    static final String WRONG_Q2 = "30000000-0000-0000-0000-000000000201";

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;

    record Res(int status, String body, JsonNode node) {}

    Res call(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        MvcResult r = mvc.perform(req).andReturn();
        String s = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Res(r.getResponse().getStatus(), s, s.isBlank() ? null : json.readTree(s));
    }

    Res get(String url, String token) throws Exception {
        return call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url), token, null);
    }

    Res post(String url, String token, Object body) throws Exception {
        return call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url), token, body);
    }

    String uniqueName(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** Registrira korisnika i vraća token. */
    String register(String username) throws Exception {
        Res r = post("/api/auth/register", null, Map.of("username", username, "password", "lozinka123"));
        if (r.status() != 201) throw new AssertionError("registracija: " + r.body());
        return r.node().get("token").asString();
    }

    /** Odigra pokušaj do kraja; correct=false namjerno griješi na drugom pitanju. */
    JsonNode playToEnd(String token, JsonNode view, boolean correct) throws Exception {
        while ("IN_PROGRESS".equals(view.get("status").asString())) {
            String qid = view.get("currentQuestion").get("id").asString();
            List<String> answer = !correct && qid.endsWith("002") ? List.of(WRONG_Q2) : CORRECT.get(qid);
            Res r = post("/api/attempts/" + view.get("attemptId").asString() + "/answers", token,
                    Map.of("questionId", qid, "selectedOptionIds", answer));
            if (r.status() != 200) throw new AssertionError("odgovor: " + r.body());
            view = r.node();
        }
        return view;
    }
}
