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
    LocalDateTime answerEndAt) {

  public static SopmodamRound create(
      Integer generation,
      String eventName,
      LocalDateTime voteStartAt,
      LocalDateTime voteEndAt,
      LocalDateTime answerEndAt) {
    return new SopmodamRound(
        null, generation, eventName, voteStartAt, voteEndAt, null, answerEndAt);
  }

  public SopmodamPhase phaseAt(LocalDateTime now) {
    return SopmodamPhase.of(this, now);
  }

  public boolean hasSelectedQuestion() {
    return selectedQuestionId != null;
  }
}
