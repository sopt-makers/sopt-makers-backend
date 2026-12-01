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
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;

class AppOfficialNoticeServiceTest {

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final long NOTICE_ID = 7L;
  private static final OfficialNotice NOTICE =
      new OfficialNotice(
          NOTICE_ID, "제목", "본문", AlarmLinkType.NONE, null, List.of(), null, NOW, NOW);

  private final OfficialNoticeRepositoryPort noticePort = mock(OfficialNoticeRepositoryPort.class);
  private final AlarmRepositoryPort alarmPort = mock(AlarmRepositoryPort.class);
  private final AppOfficialNoticeService service =
      new AppOfficialNoticeService(
          noticePort, alarmPort, Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

  @Test
  @DisplayName("발송 대상이면 공지를 돌려준다")
  void returnsReceivedNotice() {
    given(AlarmTarget.partialForCsv(37, List.of("1")), NOW.minusMinutes(1));

    assertThat(service.getReceivedNotice(1L, NOTICE_ID)).isEqualTo(NOTICE);
  }

  @Test
  @DisplayName("전체 발송이면 대상 목록과 관계없이 볼 수 있다")
  void allowsEveryoneForSendAll() {
    given(AlarmTarget.all(37), NOW.minusMinutes(1));

    assertThat(service.getReceivedNotice(999L, NOTICE_ID)).isEqualTo(NOTICE);
  }

  @Test
  @DisplayName("대상이 아니거나, 발송 전이거나, 없는 공지는 모두 같은 404다")
  void hidesNotReceivedNotice() {
    given(AlarmTarget.partialForCsv(37, List.of("1")), NOW.minusMinutes(1));
    assertNotFound(2L);

    given(AlarmTarget.partialForCsv(37, List.of("1")), NOW.plusMinutes(10));
    assertNotFound(1L);

    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.empty());
    assertNotFound(1L);
  }

  private void given(AlarmTarget target, LocalDateTime intendedAt) {
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.of(NOTICE));
    when(alarmPort.findByNoticeId(NOTICE_ID))
        .thenReturn(
            Optional.of(
                new Alarm(
                    20L,
                    AlarmStatus.SCHEDULED,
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
        .hasMessage("공지가 존재하지 않습니다.");
  }
}
