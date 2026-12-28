package org.sopt.makers.domain.playground.coffeechat.enums;

import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CoffeeChatTopicChip {
  PORTFOLIO_PROJECT_SELECTION(CoffeeChatTopicType.PORTFOLIO, "프로젝트를 어떻게 고를지 고민이에요"),
  PORTFOLIO_CONTRIBUTION(CoffeeChatTopicType.PORTFOLIO, "제 기여를 잘 보여주고 싶어요"),
  PORTFOLIO_FEEDBACK(CoffeeChatTopicType.PORTFOLIO, "포트폴리오 피드백을 받고 싶어요"),
  INTERVIEW_PREPARATION(CoffeeChatTopicType.MEETING, "면접 준비 방법이 궁금해요"),
  INTERVIEW_PROJECT_EXPLANATION(CoffeeChatTopicType.MEETING, "프로젝트를 말로 설명하기 어려워요"),
  INTERVIEW_ANSWER_REVIEW(CoffeeChatTopicType.MEETING, "면접 답변을 같이 보고 싶어요");

  private final CoffeeChatTopicType topicType;
  private final String label;

  public static List<CoffeeChatTopicChip> selectableFor(List<CoffeeChatTopicType> topicTypes) {
    return topicTypes.stream()
        .distinct()
        .flatMap(topicType -> Arrays.stream(values()).filter(chip -> chip.topicType == topicType))
        .toList();
  }
}
