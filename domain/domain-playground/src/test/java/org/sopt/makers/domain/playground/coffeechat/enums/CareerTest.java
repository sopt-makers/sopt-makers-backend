package org.sopt.makers.domain.playground.coffeechat.enums;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CareerTest {

  @Nested
  @DisplayName("fromTitle - 현재 값 매핑")
  class CurrentTitles {

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @DisplayName("현재 enum 타이틀로 역매핑된다")
    @CsvSource({
      "미선택, NONE",
      "인턴 경험, INTERN",
      "직장 경험, EMPLOYEE",
      "창업 중, STARTUP",
      "프리랜서, FREELANCER",
    })
    void currentTitleMapped(String title, Career expected) {
      assertThat(Career.fromTitle(title)).isEqualTo(expected);
    }
  }

  @Nested
  @DisplayName("fromTitle - 하위호환 매핑")
  class LegacyTitles {

    @ParameterizedTest(name = "\"{0}\" → NONE")
    @DisplayName("NONE 하위호환 타이틀이 매핑된다")
    @CsvSource({"아직 없어요", "아직없어요"})
    void legacyNoneMapped(String title) {
      assertThat(Career.fromTitle(title)).isEqualTo(Career.NONE);
    }

    @Test
    @DisplayName("인턴 경험만 있어요 → INTERN")
    void legacyInternMapped() {
      assertThat(Career.fromTitle("인턴 경험만 있어요")).isEqualTo(Career.INTERN);
    }

    @ParameterizedTest(name = "\"{0}\" → EMPLOYEE")
    @DisplayName("주니어/미들/시니어 하위호환 타이틀이 EMPLOYEE로 매핑된다")
    @CsvSource({
      "주니어 (0-3년)",
      "주니어",
      "미들 (4-8년)",
      "미들",
      "시니어 (9년 이상)",
      "시니어",
    })
    void legacyEmployeeTitlesMapped(String title) {
      assertThat(Career.fromTitle(title)).isEqualTo(Career.EMPLOYEE);
    }

    @Test
    @DisplayName("창업 중이에요 → STARTUP")
    void legacyStartupMapped() {
      assertThat(Career.fromTitle("창업 중이에요")).isEqualTo(Career.STARTUP);
    }

    @Test
    @DisplayName("프리랜서예요 → FREELANCER")
    void legacyFreelancerMapped() {
      assertThat(Career.fromTitle("프리랜서예요")).isEqualTo(Career.FREELANCER);
    }
  }

  @Nested
  @DisplayName("fromTitle - 알 수 없는 값")
  class UnknownTitle {

    @Test
    @DisplayName("알 수 없는 값이면 IllegalArgumentException을 던진다")
    void unknownTitleThrows() {
      assertThatThrownBy(() -> Career.fromTitle("알 수 없는 값"))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("null이면 예외를 던진다")
    void nullTitleThrows() {
      assertThatThrownBy(() -> Career.fromTitle(null)).isInstanceOf(Exception.class);
    }
  }
}
