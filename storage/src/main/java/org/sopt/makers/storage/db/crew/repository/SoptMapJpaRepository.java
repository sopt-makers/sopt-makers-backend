package org.sopt.makers.storage.db.crew.repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.sopt.makers.storage.db.crew.entity.SoptMapEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoptMapJpaRepository extends JpaRepository<SoptMapEntity, Long> {

  boolean existsByPlaceName(String placeName);

  boolean existsByCreatorId(Long creatorId);

  boolean existsByCreatorIdAndId(Long creatorId, Long id);

  List<SoptMapEntity> findAllByCreatedAtBetweenOrderByIdAsc(
      LocalDateTime startAt, LocalDateTime endAt);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select m from SoptMapEntity m where m.id = :id")
  Optional<SoptMapEntity> lockById(@Param("id") Long id);
}
