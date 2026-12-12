package org.sopt.makers.domain.playground.sopmodam.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SopmodamMemberType {
  ACTIVE_YB(true, false),
  ACTIVE_OB(true, true),
  HONORARY(false, true),
  NOT_TARGET(false, false);

  private final boolean canVote;
  private final boolean canAnswer;
}
