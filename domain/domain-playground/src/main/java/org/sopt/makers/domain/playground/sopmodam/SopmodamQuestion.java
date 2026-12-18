package org.sopt.makers.domain.playground.sopmodam;

public record SopmodamQuestion(
    Long id, Long roundId, String content, boolean isSelected, int voteCount) {

  public static SopmodamQuestion create(Long roundId, String content) {
    return new SopmodamQuestion(null, roundId, content, false, 0);
  }
}
