package org.sopt.makers.storage.db.playground.sopmodam.repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamRoundEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SopmodamRoundJpaRepository extends JpaRepository<SopmodamRoundEntity, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM SopmodamRoundEntity r WHERE r.id = :roundId")
  Optional<SopmodamRoundEntity> findByIdForUpdate(@Param("roundId") Long roundId);

  List<SopmodamRoundEntity> findAllByOrderByVoteStartAtDesc();

  Optional<SopmodamRoundEntity> findFirstByVoteStartAtLessThanEqualOrderByVoteStartAtDesc(
      LocalDateTime now);

  @Query(
      """
      SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
      FROM SopmodamRoundEntity r
      WHERE r.voteStartAt < :answerEndAt
        AND r.answerEndAt > :voteStartAt
      """)
  boolean existsOverlapping(
      @Param("voteStartAt") LocalDateTime voteStartAt,
      @Param("answerEndAt") LocalDateTime answerEndAt);

  @Query(
      """
      SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
      FROM SopmodamRoundEntity r
      WHERE r.id <> :roundId
        AND r.voteStartAt < :answerEndAt
        AND r.answerEndAt > :voteStartAt
      """)
  boolean existsOverlappingExcept(
      @Param("roundId") Long roundId,
      @Param("voteStartAt") LocalDateTime voteStartAt,
      @Param("answerEndAt") LocalDateTime answerEndAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      UPDATE SopmodamRoundEntity r SET r.selectedQuestionId = :questionId
      WHERE r.id = :roundId AND r.selectedQuestionId IS NULL
      """)
  int selectQuestionIfAbsent(@Param("roundId") Long roundId, @Param("questionId") Long questionId);
}
