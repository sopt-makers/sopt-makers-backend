package org.sopt.makers.domain.playground.coffeechat;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.coffeechat.enums.Career;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatSection;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.enums.MeetingType;

class CoffeeChatTest {

  private static final LocalDateTime OPENED_AT = LocalDateTime.of(2026, 12, 1, 12, 0);

  @Test
  @DisplayName("최초 오픈부터 30일 동안만 신규로 표시한다")
  void newForThirtyDays() {
    assertThat(coffeeChat(true).isNew(OPENED_AT.plusDays(30).minusNanos(1))).isTrue();
    assertThat(coffeeChat(true).isNew(OPENED_AT.plusDays(30))).isFalse();
  }

  @Test
  @DisplayName("숨긴 동안은 신규가 아니고, 다시 공개하면 남은 기간만 신규로 표시한다")
  void hiddenIsNotNew() {
    CoffeeChat hidden = coffeeChat(false);

    assertThat(hidden.isNew(OPENED_AT.plusDays(10))).isFalse();
    assertThat(hidden.withActive(true).isNew(OPENED_AT.plusDays(20))).isTrue();
    assertThat(hidden.withActive(true).isNew(OPENED_AT.plusDays(31))).isFalse();
  }

  private CoffeeChat coffeeChat(boolean active) {
    return new CoffeeChat(
        1L,
        1L,
        active,
        Career.NONE,
        null,
        List.of(CoffeeChatSection.ETC),
        "제목",
        List.of(CoffeeChatTopicType.ETC),
        "소개",
        MeetingType.ONLINE,
        null,
        OPENED_AT,
        OPENED_AT);
  }
}
