package org.sopt.makers.domain.playground.sopmodam.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;

public interface SopmodamVoteRepositoryPort {

  // 회차당 1인 1표 유니크 제약에 걸리면 SopmodamException(ALREADY_VOTED)
  void save(SopmodamQuestionVote vote);

  boolean existsByRoundIdAndMemberId(Long roundId, Long memberId);

  Optional<Long> findVotedQuestionId(Long roundId, Long memberId);

  List<Long> findMemberIdsByRoundId(Long roundId);
}
