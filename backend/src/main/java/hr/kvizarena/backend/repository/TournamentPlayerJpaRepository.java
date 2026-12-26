package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.TournamentPlayerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TournamentPlayerJpaRepository
        extends JpaRepository<TournamentPlayerEntity, TournamentPlayerEntity.Key> {
    List<TournamentPlayerEntity> findByTournamentIdOrderByJoinedAtAsc(UUID tournamentId);

    Optional<TournamentPlayerEntity> findByTournamentIdAndUserId(UUID tournamentId, UUID userId);

    long countByTournamentId(UUID tournamentId);
}
