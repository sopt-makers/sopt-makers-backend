package org.sopt.makers.domain.admin.officialnotice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;

class AppOfficialNoticeServiceTest {

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final long NOTICE_ID = 7L;
  private static final AlarmTarget CSV_USER_1 = AlarmTarget.partialForCsv(37, List.of("1"));
  private static final OfficialNotice NOTICE =
      new OfficialNotice(
          NOTICE_ID, "제목", "본문", AlarmLinkType.NONE, null, List.of(), null, NOW, NOW, null, null);

  private final OfficialNoticeRepositoryPort noticePort = mock(OfficialNoticeRepositoryPort.class);
  private final AlarmRepositoryPort alarmPort = mock(AlarmRepositoryPort.class);
  private final AppOfficialNoticeService service =
      new AppOfficialNoticeService(
          noticePort, alarmPort, Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

  @Test
  @DisplayName("발송 대상이면 공지를 돌려준다")
  void returnsReceivedNotice() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.SCHEDULED, NOW.minusMinutes(1));

    assertThat(service.getReceivedNotice(1L, NOTICE_ID)).isEqualTo(NOTICE);
  }

  @Test
  @DisplayName("예약 시각과 같은 순간부터 볼 수 있다")
  void returnsNoticeAtIntendedTime() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.SCHEDULED, NOW);

    assertThat(service.getReceivedNotice(1L, NOTICE_ID)).isEqualTo(NOTICE);
  }

  @Test
  @DisplayName("전체 발송이면 대상 목록과 관계없이 볼 수 있다")
  void allowsEveryoneForSendAll() {
    stubSentAlarm(AlarmTarget.all(37), AlarmStatus.SCHEDULED, NOW.minusMinutes(1));

    assertThat(service.getReceivedNotice(999L, NOTICE_ID)).isEqualTo(NOTICE);
  }

  @Test
  @DisplayName("발송 대상이 아니면 404다")
  void hidesFromNonTarget() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.SCHEDULED, NOW.minusMinutes(1));

    assertNotFound(2L);
  }

  @Test
  @DisplayName("예약 시각 전이면 404다")
  void hidesBeforeIntendedTime() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.SCHEDULED, NOW.plusMinutes(10));

    assertNotFound(1L);
  }

  @Test
  @DisplayName("상태가 먼저 완료로 바뀌어도 예약 시각 전이면 404다")
  void hidesBeforeIntendedTimeEvenIfCompleted() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.COMPLETED, NOW.plusMinutes(10));

    assertNotFound(1L);
  }

  @Test
  @DisplayName("발송 실패로 기록된 공지는 404다")
  void hidesFailedAlarm() {
    stubSentAlarm(CSV_USER_1, AlarmStatus.FAILED, NOW.minusMinutes(1));

    assertNotFound(1L);
  }

  @Test
  @DisplayName("발송 정보가 없으면 404다")
  void hidesWithoutAlarm() {
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.of(NOTICE));
    when(alarmPort.findFirstSendByNoticeId(NOTICE_ID)).thenReturn(Optional.empty());

    assertNotFound(1L);
  }

  @Test
  @DisplayName("없거나 삭제된 공지는 404다")
  void hidesMissingNotice() {
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.empty());

    assertNotFound(1L);
  }

  private void stubSentAlarm(AlarmTarget target, AlarmStatus status, LocalDateTime intendedAt) {
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.of(NOTICE));
    when(alarmPort.findFirstSendByNoticeId(NOTICE_ID))
        .thenReturn(
            Optional.of(
                new Alarm(
                    20L,
                    status,
                    AlarmType.RESERVED,
                    target,
                    AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
                    intendedAt,
                    null,
                    NOW,
                    NOTICE_ID)));
  }

  private void assertNotFound(long userId) {
    assertThatThrownBy(() -> service.getReceivedNotice(userId, NOTICE_ID))
        .isInstanceOf(OfficialNoticeException.class)
        .extracting("error")
        .isEqualTo(OfficialNoticeFailure.NOT_FOUND_NOTICE);
  }
}
