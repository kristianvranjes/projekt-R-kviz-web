package hr.kvizarena.backend.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerOption {
    private UUID id;
    private String text;
    private boolean correct;
}
