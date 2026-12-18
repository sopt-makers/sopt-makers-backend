package org.sopt.makers.domain.playground.sopmodam.service;

import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ANSWER_NOT_ALLOWED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.VOTE_NOT_ALLOWED;

import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamMemberType;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.springframework.stereotype.Component;

@Component
public class SopmodamMemberPolicy {

  // 경험담 알림은 이 기수 이후 명예기수까지만 보낸다. 답변 권한(canAnswer)과는 별개다
  public static final int ANSWER_NOTIFICATION_MIN_GENERATION = 34;

  public SopmodamMemberType resolveType(SopmodamUser user, int roundGeneration) {
    Integer lastGeneration = user.lastGeneration();
    if (lastGeneration == null || lastGeneration > roundGeneration) {
      return SopmodamMemberType.NOT_TARGET;
    }
    if (lastGeneration < roundGeneration) {
      return SopmodamMemberType.HONORARY;
    }

    boolean hasPreviousSoptActivity =
        user.activities().stream()
            .anyMatch(activity -> activity.isSopt() && activity.generation() < roundGeneration);
    return hasPreviousSoptActivity ? SopmodamMemberType.ACTIVE_OB : SopmodamMemberType.ACTIVE_YB;
  }

  public boolean isVoteNotificationTarget(SopmodamUser user, int roundGeneration) {
    return resolveType(user, roundGeneration).isCanVote();
  }

  public boolean isAnswerNotificationTarget(SopmodamUser user, int roundGeneration) {
    SopmodamMemberType memberType = resolveType(user, roundGeneration);
    if (memberType == SopmodamMemberType.HONORARY) {
      return user.lastGeneration() >= ANSWER_NOTIFICATION_MIN_GENERATION;
    }
    return memberType.isCanAnswer();
  }

  public void validateCanVote(SopmodamMemberType memberType) {
    if (!memberType.isCanVote()) {
      throw new SopmodamException(VOTE_NOT_ALLOWED);
    }
  }

  public void validateCanAnswer(SopmodamMemberType memberType) {
    if (!memberType.isCanAnswer()) {
      throw new SopmodamException(ANSWER_NOT_ALLOWED);
    }
  }
}
