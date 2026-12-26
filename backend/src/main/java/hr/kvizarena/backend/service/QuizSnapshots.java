package hr.kvizarena.backend.service;

import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import hr.kvizarena.backend.model.Quiz;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pretvara kviz u JSON kopiju i natrag. Kopija sadrži točne odgovore i nikad ne ide klijentu.
 * Čita i piše izravno polja modela, da imena polja budu ista u oba smjera.
 */
@Component
public class QuizSnapshots {

    private final JsonMapper json = JsonMapper.builder()
            .changeDefaultVisibility(v -> v
                    .withFieldVisibility(Visibility.ANY)
                    .withGetterVisibility(Visibility.NONE)
                    .withIsGetterVisibility(Visibility.NONE)
                    .withSetterVisibility(Visibility.NONE))
            .build();

    public String toJson(Quiz quiz) {
        return json.writeValueAsString(quiz);
    }

    public Quiz fromJson(String content) {
        return json.readValue(content, Quiz.class);
    }
}
