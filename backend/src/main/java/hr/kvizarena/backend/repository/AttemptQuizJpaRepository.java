package hr.kvizarena.backend.repository;

import hr.kvizarena.backend.entity.AttemptQuizEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AttemptQuizJpaRepository extends JpaRepository<AttemptQuizEntity, UUID> {
}
