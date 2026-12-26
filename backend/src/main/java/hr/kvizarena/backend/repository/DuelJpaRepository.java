package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.DuelEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DuelJpaRepository extends JpaRepository<DuelEntity, UUID> {
    Optional<DuelEntity> findByCode(String code);

    boolean existsByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DuelEntity d where d.id = :id")
    Optional<DuelEntity> lockById(@Param("id") UUID id);

    @Query("select d from DuelEntity d where d.challengerAttemptId = :a or d.opponentAttemptId = :a")
    Optional<DuelEntity> findByAttemptId(@Param("a") UUID attemptId);

    @Query("select d from DuelEntity d where d.challengerId = :u or d.opponentId = :u order by d.createdAt desc")
    List<DuelEntity> findByUser(@Param("u") UUID userId);

    @Query("""
            select d.id from DuelEntity d
            where d.status in (hr.kvizarena.backend.entity.DuelStatus.OPEN, hr.kvizarena.backend.entity.DuelStatus.ACCEPTED)
              and d.deadline < :now""")
    List<UUID> findOverdueIds(@Param("now") Instant now);

    @Query("""
            select d from DuelEntity d
            where d.status = hr.kvizarena.backend.entity.DuelStatus.COMPLETED
              and ((d.challengerId = :a and d.opponentId = :b) or (d.challengerId = :b and d.opponentId = :a))
            order by d.completedAt desc""")
    List<DuelEntity> findHeadToHead(@Param("a") UUID a, @Param("b") UUID b);

    List<DuelEntity> findByTournamentIdOrderByRoundAscPositionAsc(UUID tournamentId);

    Optional<DuelEntity> findByTournamentIdAndRoundAndPosition(UUID tournamentId, int round, int position);
}
