package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.TournamentEntity;
import hr.kvizarena.backend.entity.TournamentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TournamentJpaRepository extends JpaRepository<TournamentEntity, UUID> {
    Optional<TournamentEntity> findByCode(String code);

    boolean existsByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TournamentEntity t where t.id = :id")
    Optional<TournamentEntity> lockById(@Param("id") UUID id);

    List<TournamentEntity> findTop50ByStatusInOrderByCreatedAtDesc(Collection<TournamentStatus> statuses);
}
