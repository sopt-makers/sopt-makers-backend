package org.sopt.makers.domain.playground.sopmodam;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SopmodamRoundTest {

  @Test
  @DisplayName("답변 공개 마감이 없으면 공개가 끝나지 않는다")
  void 공개_마감이_없으면_끝나지_않는다() {
    assertThat(round(null).isRevealEnded(LocalDateTime.of(2099, 1, 1, 0, 0))).isFalse();
  }

  @ParameterizedTest(name = "{0} → {1}")
  @DisplayName("답변 공개 마감 시각 정각부터 공개가 끝난 것으로 본다")
  @CsvSource({"2026-11-19T23:59:59.999999999, false", "2026-11-20T00:00:00, true"})
  void 공개_마감_경계(LocalDateTime now, boolean expected) {
    assertThat(round(LocalDateTime.of(2026, 11, 20, 0, 0)).isRevealEnded(now)).isEqualTo(expected);
  }

  private static SopmodamRound round(LocalDateTime revealEndAt) {
    return SopmodamRound.create(
        37,
        "SOPT 첫 협업",
        LocalDateTime.of(2026, 10, 10, 0, 0),
        LocalDateTime.of(2026, 10, 15, 0, 0),
        LocalDateTime.of(2026, 11, 5, 0, 0),
        revealEndAt);
  }
}
