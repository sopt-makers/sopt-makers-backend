package org.sopt.makers.storage.db.playground.sopmodam.repository;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamQuestionVoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SopmodamQuestionVoteJpaRepository
    extends JpaRepository<SopmodamQuestionVoteEntity, Long> {

  boolean existsByRoundIdAndMemberId(Long roundId, Long memberId);

  @Query(
      """
      SELECT v.questionId FROM SopmodamQuestionVoteEntity v
      WHERE v.roundId = :roundId AND v.memberId = :memberId
      """)
  Optional<Long> findQuestionIdByRoundIdAndMemberId(
      @Param("roundId") Long roundId, @Param("memberId") Long memberId);

  @Query("SELECT v.memberId FROM SopmodamQuestionVoteEntity v WHERE v.roundId = :roundId")
  List<Long> findMemberIdsByRoundId(@Param("roundId") Long roundId);
}
