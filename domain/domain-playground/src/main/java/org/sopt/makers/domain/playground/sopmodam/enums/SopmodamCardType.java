package org.sopt.makers.domain.playground.sopmodam.enums;

import java.util.Optional;

public enum SopmodamCardType {
  VOTE,
  ANSWER_PREPARING,
  ANSWER_COLLECTING,
  REVEALED;

  public static Optional<SopmodamCardType> of(SopmodamPhase phase, SopmodamMemberType memberType) {
    if (memberType == SopmodamMemberType.NOT_TARGET) {
      return Optional.empty();
    }
    return switch (phase) {
      case SCHEDULED -> Optional.empty();
      case VOTING ->
          memberType == SopmodamMemberType.HONORARY ? Optional.empty() : Optional.of(VOTE);
      case ANSWERING ->
          memberType == SopmodamMemberType.ACTIVE_YB
              ? Optional.of(ANSWER_PREPARING)
              : Optional.of(ANSWER_COLLECTING);
      case REVEALED -> Optional.of(REVEALED);
    };
  }
}
