package org.sopt.makers.domain.playground.sopmodam;

import java.time.LocalDateTime;

public record SopmodamAnswer(
    Long id,
    Long questionId,
    Long memberId,
    String content,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {

  public static SopmodamAnswer create(Long questionId, Long memberId, String content) {
    return new SopmodamAnswer(null, questionId, memberId, content, null, null);
  }

  public boolean isWrittenBy(Long memberId) {
    return this.memberId.equals(memberId);
  }
}
