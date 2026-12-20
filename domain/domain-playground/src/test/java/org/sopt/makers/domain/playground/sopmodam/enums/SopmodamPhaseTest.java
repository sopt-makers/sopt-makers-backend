package org.sopt.makers.domain.playground.sopmodam.enums;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;

class SopmodamPhaseTest {

  private final SopmodamRound round =
      SopmodamRound.create(
          37,
          "SOPT 첫 협업",
          LocalDateTime.of(2026, 10, 10, 0, 0),
          LocalDateTime.of(2026, 10, 15, 0, 0),
          LocalDateTime.of(2026, 11, 5, 0, 0),
          null);

  @ParameterizedTest(name = "{0} → {1}")
  @DisplayName("경계 시각의 직전과 정각에서 단계가 바뀐다 (시작 포함, 종료 미포함)")
  @CsvSource({
    "2026-10-01T00:00:00,           SCHEDULED",
    "2026-10-09T23:59:59.999999999, SCHEDULED",
    "2026-10-10T00:00:00,           VOTING",
    "2026-10-14T23:59:59.999999999, VOTING",
    "2026-10-15T00:00:00,           ANSWERING",
    "2026-11-04T23:59:59.999999999, ANSWERING",
    "2026-11-05T00:00:00,           REVEALED",
    "2027-03-01T00:00:00,           REVEALED",
  })
  void 경계_시각_판정(LocalDateTime now, SopmodamPhase expected) {
    assertThat(SopmodamPhase.of(round, now)).isEqualTo(expected);
    assertThat(round.phaseAt(now)).isEqualTo(expected);
  }

  @ParameterizedTest(name = "{0} → {1}")
  @DisplayName("답변 모집·공개 단계만 투표가 끝난 단계다")
  @CsvSource({"SCHEDULED, false", "VOTING, false", "ANSWERING, true", "REVEALED, true"})
  void 투표_종료_여부(SopmodamPhase phase, boolean expected) {
    assertThat(phase.isVoteEnded()).isEqualTo(expected);
  }
}
