package org.sopt.makers.domain.playground.coffeechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType.CAREER;
import static org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType.ETC;
import static org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType.MEETING;
import static org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType.PORTFOLIO;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatException;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure;

class CoffeeChatRequestMessageTest {

  @Test
  @DisplayName("칩만 고르면 주제별로 묶고 추가 메시지 영역을 넣지 않는다")
  void chipsOnly() {
    String body =
        body(
            List.of(PORTFOLIO, MEETING, ETC),
            List.of(
                "INTERVIEW_PREPARATION", "PORTFOLIO_CONTRIBUTION", "PORTFOLIO_PROJECT_SELECTION"),
            "  ");

    assertThat(body)
        .isEqualTo(
            """
            [포트폴리오]
            프로젝트를 어떻게 고를지 고민이에요
            제 기여를 잘 보여주고 싶어요

            [면접]
            면접 준비 방법이 궁금해요""");
  }

  @Test
  @DisplayName("칩과 메시지를 함께 보내면 칩 아래에 추가 메시지를 붙인다")
  void chipsWithMessage() {
    assertThat(body(List.of(MEETING), List.of("INTERVIEW_PREPARATION"), "안녕하세요"))
        .isEqualTo("[면접]\n면접 준비 방법이 궁금해요\n\n[추가 메시지]\n안녕하세요");
  }

  @Test
  @DisplayName("메시지만 보내면 나누고 싶은 이야기 아래에 표시한다")
  void messageOnly() {
    assertThat(body(List.of(PORTFOLIO), null, "안녕하세요")).isEqualTo("[나누고 싶은 이야기]\n안녕하세요");
    assertThat(body(List.of(ETC), List.of(), "안녕하세요")).isEqualTo("[나누고 싶은 이야기]\n안녕하세요");
  }

  @Test
  @DisplayName("칩도 메시지도 없으면 보낼 수 없다")
  void requiresChipOrMessage() {
    assertFailure(
        List.of(PORTFOLIO, ETC), List.of(), " \n", CoffeeChatFailure.CHIP_OR_MESSAGE_REQUIRED);
  }

  @Test
  @DisplayName("고를 수 있는 칩이 없는 회원에게는 메시지가 필수다")
  void requiresMessageWithoutSelectableChips() {
    assertFailure(List.of(ETC), null, null, CoffeeChatFailure.MESSAGE_REQUIRED);
    assertFailure(List.of(CAREER), null, " ", CoffeeChatFailure.MESSAGE_REQUIRED);
  }

  @Test
  @DisplayName("없는 칩이거나 등록하지 않은 주제의 칩이면 메시지가 있어도 보낼 수 없다")
  void rejectsUnselectableChip() {
    assertFailure(
        List.of(PORTFOLIO), List.of("UNKNOWN"), "안녕하세요", CoffeeChatFailure.INVALID_TOPIC_CHIP);
    assertFailure(
        List.of(PORTFOLIO),
        List.of("PORTFOLIO_FEEDBACK", "INTERVIEW_PREPARATION"),
        "안녕하세요",
        CoffeeChatFailure.INVALID_TOPIC_CHIP);
  }

  private String body(List<CoffeeChatTopicType> topics, List<String> chipCodes, String message) {
    return CoffeeChatRequestMessage.of(topics, chipCodes, message).toBody();
  }

  private void assertFailure(
      List<CoffeeChatTopicType> topics,
      List<String> chipCodes,
      String message,
      CoffeeChatFailure failure) {
    assertThatThrownBy(() -> CoffeeChatRequestMessage.of(topics, chipCodes, message))
        .isInstanceOfSatisfying(
            CoffeeChatException.class, e -> assertThat(e.getError()).isEqualTo(failure));
  }
}
