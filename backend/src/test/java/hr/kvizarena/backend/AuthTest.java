package hr.kvizarena.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthTest extends ApiTestSupport {

    @Autowired JdbcTemplate jdbc;

    @Test
    void registracijaPrijavaOdjava() throws Exception {
        String name = uniqueName("ana");
        String token = register(name);

        Res me = get("/api/auth/me", token);
        assertEquals(200, me.status());
        assertEquals(name, me.node().get("username").asString());
        assertEquals(1000, me.node().get("elo").asInt());

        // lozinka je spremljena kao BCrypt hash, a token samo kao hash
        String hash = jdbc.queryForObject("select lozinka_hash from korisnik where korisnicko_ime = ?", String.class, name);
        assertTrue(hash.startsWith("$2"));
        assertEquals(0, jdbc.queryForObject("select count(*) from sesija where token_hash = ?", Integer.class, token));

        assertEquals(409, post("/api/auth/register", null, Map.of("username", name.toUpperCase(), "password", "lozinka123")).status());
        assertEquals(401, post("/api/auth/login", null, Map.of("username", name, "password", "kriva-lozinka")).status());
        assertEquals(401, post("/api/auth/login", null, Map.of("username", uniqueName("nema"), "password", "lozinka123")).status());

        Res login = post("/api/auth/login", null, Map.of("username", name, "password", "lozinka123"));
        assertEquals(200, login.status());
        String second = login.node().get("token").asString();

        assertEquals(204, post("/api/auth/logout", second, null).status());
        assertEquals(401, get("/api/auth/me", second).status());
        assertEquals(200, get("/api/auth/me", token).status());
    }

    @Test
    void neispravnaRegistracija() throws Exception {
        assertEquals(400, post("/api/auth/register", null, Map.of("username", "a", "password", "lozinka123")).status());
        assertEquals(400, post("/api/auth/register", null, Map.of("username", uniqueName("kratka"), "password", "123")).status());
    }

    @Test
    void kvizoviTrazePrijavu() throws Exception {
        assertEquals(401, get("/api/quizzes/" + QUIZ + "/edit", null).status());
        assertEquals(200, get("/api/quizzes", null).status());
        assertEquals(0, get("/api/quizzes/mine", null).node().size());
    }
}
