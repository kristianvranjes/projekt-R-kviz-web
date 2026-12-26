package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.ResultEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResultJpaRepository extends JpaRepository<ResultEntity, UUID> {
    List<ResultEntity> findByUserIdOrderByCompletedAtDesc(UUID userId);

    List<ResultEntity> findByQuizIdOrderByCompletedAtDesc(UUID quizId);
}
