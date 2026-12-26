package hr.kvizarena.backend.dto.res;

import java.util.List;

public record HeadToHeadResponse(
        UserResponse me,
        UserResponse opponent,
        int wins,
        int losses,
        int draws,
        List<DuelResponse> duels
) {
}
