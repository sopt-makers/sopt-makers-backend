package org.sopt.makers.domain.playground.sopmodam.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;

public interface SopmodamAnswerRepositoryPort {

  // 질문당 1인 1답변 유니크 제약에 걸리면 SopmodamException(ALREADY_ANSWERED)
  SopmodamAnswer save(SopmodamAnswer answer);

  SopmodamAnswer updateContent(Long answerId, String content);

  Optional<SopmodamAnswer> findById(Long answerId);

  Optional<SopmodamAnswer> findByRoundIdAndMemberId(Long roundId, Long memberId);

  boolean existsByQuestionIdAndMemberId(Long questionId, Long memberId);

  boolean existsByRoundIdAndMemberId(Long roundId, Long memberId);

  long countByRoundId(Long roundId);

  List<SopmodamAnswer> findAllByRoundId(Long roundId);

  List<Long> findMemberIdsByRoundId(Long roundId);
}
