package org.sopt.makers.domain.playground.sopmodam.enums;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;

public enum SopmodamPhase {
  SCHEDULED,
  VOTING,
  ANSWERING,
  REVEALED;

  public static SopmodamPhase of(SopmodamRound round, LocalDateTime now) {
    if (now.isBefore(round.voteStartAt())) {
      return SCHEDULED;
    }
    if (now.isBefore(round.voteEndAt())) {
      return VOTING;
    }
    if (now.isBefore(round.answerEndAt())) {
      return ANSWERING;
    }
    return REVEALED;
  }

  public boolean isVoteEnded() {
    return this == ANSWERING || this == REVEALED;
  }
}
