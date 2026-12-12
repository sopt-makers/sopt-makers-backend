package org.sopt.makers.storage.db.playground.sopmodam.repository;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamQuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SopmodamQuestionJpaRepository extends JpaRepository<SopmodamQuestionEntity, Long> {

  List<SopmodamQuestionEntity> findAllByRoundIdOrderByIdAsc(Long roundId);

  Optional<SopmodamQuestionEntity> findByIdAndRoundId(Long id, Long roundId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "UPDATE SopmodamQuestionEntity q SET q.voteCount = q.voteCount + 1 WHERE q.id = :questionId")
  int increaseVoteCount(@Param("questionId") Long questionId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      UPDATE SopmodamQuestionEntity q
      SET q.isSelected = CASE WHEN q.id = :questionId THEN true ELSE false END
      WHERE q.roundId = :roundId
      """)
  void markSelected(@Param("roundId") Long roundId, @Param("questionId") Long questionId);
}
