package org.sopt.makers.domain.admin.alarm;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AlarmTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final AlarmContent CONTENT =
      AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE);

  @Test
  @DisplayName("예약 시각 전의 예약은 상태값과 관계없이 발송 전이다")
  void reservedBeforeIntendedAtIsWaiting() {
    Alarm alarm =
        Alarm.scheduled(AlarmTarget.all(36), CONTENT, NOW.plusMinutes(5))
            .complete(NOW); // 상태 콜백이 잘못 와도

    assertThat(alarm.isWaitingToSend(NOW)).isTrue();
    assertThat(alarm.isSent(NOW)).isFalse();
    assertThat(alarm.statusAt(NOW)).isEqualTo(AlarmStatus.SCHEDULED);
  }

  @Test
  @DisplayName("예약 시각이 지난 예약은 상태 콜백이 없어도 발송된 것으로 본다")
  void reservedAfterIntendedAtIsSent() {
    Alarm alarm = Alarm.scheduled(AlarmTarget.all(36), CONTENT, NOW.minusMinutes(1));

    assertThat(alarm.isWaitingToSend(NOW)).isFalse();
    assertThat(alarm.isSent(NOW)).isTrue();
    assertThat(alarm.statusAt(NOW)).isEqualTo(AlarmStatus.COMPLETED);
  }

  @Test
  @DisplayName("실패로 기록된 알림은 발송된 것으로 보지 않는다")
  void failedIsNotSent() {
    Alarm alarm =
        new Alarm(
            1L,
            AlarmStatus.FAILED,
            AlarmType.INSTANT,
            AlarmTarget.all(36),
            CONTENT,
            NOW.minusHours(1),
            null,
            null,
            7L);

    assertThat(alarm.isSent(NOW)).isFalse();
    assertThat(alarm.statusAt(NOW)).isEqualTo(AlarmStatus.FAILED);
  }

  @Test
  @DisplayName("전체 발송은 누구나 받은 것으로 보고, 그 외에는 대상 목록으로 확인한다")
  void includesUser() {
    assertThat(AlarmTarget.all(36).includes(99L)).isTrue();

    AlarmTarget csv = AlarmTarget.partialForCsv(36, List.of("1", "2"));
    assertThat(csv.includes(2L)).isTrue();
    assertThat(csv.includes(3L)).isFalse();
    assertThat(AlarmTarget.partialForCsv(36, null).includes(1L)).isFalse();

    // 레거시는 targetType이 ALL이면 모두 허용하지만, 여기서는 sendAll일 때만 허용한다.
    // 공식 공지는 ALL에 파트를 붙일 수 없어 결과가 같다.
    AlarmTarget partForAll = AlarmTarget.partialForAll(36, AlarmTargetPart.SERVER, List.of("1"));
    assertThat(partForAll.includes(1L)).isTrue();
    assertThat(partForAll.includes(2L)).isFalse();
  }
}
