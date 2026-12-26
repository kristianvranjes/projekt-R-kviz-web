package hr.kvizarena.backend.dto.res;

import java.util.UUID;

public record LeaderboardEntryResponse(
        int rank,
        UUID userId,
        String username,
        int elo,
        int played,
        int wins,
        int losses,
        int draws
) {
}
