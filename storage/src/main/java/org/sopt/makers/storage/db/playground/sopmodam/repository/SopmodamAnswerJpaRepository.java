package org.sopt.makers.storage.db.playground.sopmodam.repository;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamAnswerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SopmodamAnswerJpaRepository extends JpaRepository<SopmodamAnswerEntity, Long> {

  boolean existsByQuestionIdAndMemberId(Long questionId, Long memberId);

  @Query(
      """
      SELECT COUNT(a) FROM SopmodamAnswerEntity a
      JOIN SopmodamQuestionEntity q ON q.id = a.questionId
      WHERE q.roundId = :roundId
      """)
  long countByRoundId(@Param("roundId") Long roundId);

  @Query(
      """
      SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
      FROM SopmodamAnswerEntity a
      JOIN SopmodamQuestionEntity q ON q.id = a.questionId
      WHERE q.roundId = :roundId AND a.memberId = :memberId
      """)
  boolean existsByRoundIdAndMemberId(
      @Param("roundId") Long roundId, @Param("memberId") Long memberId);

  @Query(
      """
      SELECT a FROM SopmodamAnswerEntity a
      JOIN SopmodamQuestionEntity q ON q.id = a.questionId
      WHERE q.roundId = :roundId AND a.memberId = :memberId
      """)
  Optional<SopmodamAnswerEntity> findByRoundIdAndMemberId(
      @Param("roundId") Long roundId, @Param("memberId") Long memberId);

  @Query(
      """
      SELECT a FROM SopmodamAnswerEntity a
      JOIN SopmodamQuestionEntity q ON q.id = a.questionId
      WHERE q.roundId = :roundId
      ORDER BY a.updatedAt ASC, a.id ASC
      """)
  List<SopmodamAnswerEntity> findAllByRoundIdOrderByUpdatedAtAscIdAsc(
      @Param("roundId") Long roundId);

  @Query(
      """
      SELECT a.memberId FROM SopmodamAnswerEntity a
      JOIN SopmodamQuestionEntity q ON q.id = a.questionId
      WHERE q.roundId = :roundId
      """)
  List<Long> findMemberIdsByRoundId(@Param("roundId") Long roundId);
}
