package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.AttemptEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttemptJpaRepository extends JpaRepository<AttemptEntity, UUID> {
    /** Zaključava pokušaj do kraja transakcije, da se dva odgovora ne obrade istovremeno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AttemptEntity a where a.id = :id")
    Optional<AttemptEntity> lockById(@Param("id") UUID id);

    List<AttemptEntity> findByUserIdOrderByStartedAtDesc(UUID userId);

    List<AttemptEntity> findByQuizIdOrderByStartedAtDesc(UUID quizId);

    List<AttemptEntity> findByUserIdAndQuizIdOrderByStartedAtDesc(UUID userId, UUID quizId);
}
