package org.sopt.makers.domain.playground.coffeechat.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Career {
  NONE("미선택"),
  INTERN("인턴 경험"),
  EMPLOYEE("직장 경험"),
  STARTUP("창업 중"),
  FREELANCER("프리랜서");

  private final String title;

  @JsonCreator
  public static Career fromTitle(String value) {
    for (Career c : Career.values()) {
      if (c.title.equals(value)) return c;
    }
    // 이전 값 하위 호환
    return switch (value) {
      case "아직 없어요", "아직없어요" -> NONE;
      case "인턴 경험만 있어요" -> INTERN;
      case "주니어 (0-3년)", "주니어", "미들 (4-8년)", "미들", "시니어 (9년 이상)", "시니어" -> EMPLOYEE;
      case "창업 중이에요" -> STARTUP;
      case "프리랜서예요" -> FREELANCER;
      default -> throw new IllegalArgumentException("Unknown Career title: " + value);
    };
  }

  @JsonValue
  public String getTitle() {
    return title;
  }
}
