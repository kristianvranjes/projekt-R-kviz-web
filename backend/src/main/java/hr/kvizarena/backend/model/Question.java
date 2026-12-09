package hr.kvizarena.backend.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Question {
    private UUID id;
    private String text;
    private QuestionType type;
    private int timeLimitSeconds;
    private int pts;
    private List<AnswerOption> options = new ArrayList<>();
}
