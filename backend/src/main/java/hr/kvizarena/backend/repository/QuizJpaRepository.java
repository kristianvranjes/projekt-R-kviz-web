package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.QuizEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface QuizJpaRepository extends JpaRepository<QuizEntity, UUID> {
    @Query("select q from QuizEntity q where q.publicQuiz = true")
    List<QuizEntity> findAllPublic();

    List<QuizEntity> findByOwnerId(UUID ownerId);
}