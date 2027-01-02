package org.sopt.makers.domain.playground.coffeechat.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Career {
  NONE("아직 없어요"),
  INTERN("인턴 경험만 있어요"),
  JUNIOR("주니어 (0-3년)"),
  MIDDLE("미들 (4-8년)"),
  SENIOR("시니어 (9년 이상)"),
  STARTUP("창업 중"),
  WORK("직장 경험"),
  FREELANCER("프리랜서");

  private final String title;

  @JsonCreator
  public static Career fromTitle(String title) {
    return Arrays.stream(Career.values())
        .filter(c -> c.title.equals(title))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unknown Career title: " + title));
  }

  @JsonValue
  public String getTitle() {
    return title;
  }
}
