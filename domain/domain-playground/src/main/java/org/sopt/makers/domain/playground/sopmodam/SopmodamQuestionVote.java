package org.sopt.makers.domain.playground.sopmodam;

public record SopmodamQuestionVote(Long id, Long roundId, Long questionId, Long memberId) {

  public static SopmodamQuestionVote create(Long roundId, Long questionId, Long memberId) {
    return new SopmodamQuestionVote(null, roundId, questionId, memberId);
  }
}
