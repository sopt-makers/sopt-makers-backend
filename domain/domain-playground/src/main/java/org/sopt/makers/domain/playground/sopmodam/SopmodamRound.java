package org.sopt.makers.domain.playground.sopmodam;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;

public record SopmodamRound(
    Long id,
    Integer generation,
    String eventName,
    LocalDateTime voteStartAt,
    LocalDateTime voteEndAt,
    Long selectedQuestionId,
    LocalDateTime answerEndAt,
    LocalDateTime revealEndAt) {

  public static SopmodamRound create(
      Integer generation,
      String eventName,
      LocalDateTime voteStartAt,
      LocalDateTime voteEndAt,
      LocalDateTime answerEndAt,
      LocalDateTime revealEndAt) {
    return new SopmodamRound(
        null, generation, eventName, voteStartAt, voteEndAt, null, answerEndAt, revealEndAt);
  }

  public SopmodamPhase phaseAt(LocalDateTime now) {
    return SopmodamPhase.of(this, now);
  }

  public boolean hasSelectedQuestion() {
    return selectedQuestionId != null;
  }

  // 공개 마감이 없으면(null) 끝나지 않는다. 다른 일정처럼 마감 시각 정각부터 끝난 것으로 본다
  public boolean isRevealEnded(LocalDateTime now) {
    return revealEndAt != null && !now.isBefore(revealEndAt);
  }
}
