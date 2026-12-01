package org.sopt.makers.domain.admin.alarm.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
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
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmService.SendInstantAlarmCommand;
import org.sopt.makers.domain.admin.alarm.service.AlarmService.SendScheduleAlarmCommand;

class AlarmServiceTest {

  private final AlarmRepositoryPort repository = mock(AlarmRepositoryPort.class);
  private final AlarmTargetResolver resolver = mock(AlarmTargetResolver.class);
  private final AlarmInstantSenderPort instantSender = mock(AlarmInstantSenderPort.class);
  private final AlarmScheduleSenderPort scheduleSender = mock(AlarmScheduleSenderPort.class);
  private final AlarmScheduleDeleterPort scheduleDeleter = mock(AlarmScheduleDeleterPort.class);
  private final AlarmService service =
      new AlarmService(repository, resolver, instantSender, scheduleSender, scheduleDeleter);

  @Test
  @DisplayName("일반 알림 API로는 공식 공지 카테고리를 보낼 수 없다")
  void rejectsOfficialNoticeCategory() {
    assertThatThrownBy(
            () ->
                service.sendInstantAlarm(
                    new SendInstantAlarmCommand(
                        "제목",
                        "본문",
                        AlarmCategory.OFFICIAL_NOTICE,
                        AlarmTargetType.CSV,
                        null,
                        37,
                        List.of("1"),
                        AlarmLinkType.NONE,
                        null)))
        .isInstanceOf(AlarmException.class);
    assertThatThrownBy(
            () ->
                service.sendScheduleAlarm(
                    new SendScheduleAlarmCommand(
                        "제목",
                        "본문",
                        AlarmCategory.OFFICIAL_NOTICE,
                        AlarmTargetType.CSV,
                        List.of("1"),
                        null,
                        37,
                        AlarmLinkType.NONE,
                        null,
                        "2030-01-01",
                        "10:00")))
        .isInstanceOf(AlarmException.class);
    verifyNoInteractions(instantSender, scheduleSender, repository);
  }

  @Test
  @DisplayName("공식 공지의 발송은 일반 알림 삭제로 지울 수 없다")
  void rejectsDeletingNoticeAlarm() {
    Alarm noticeAlarm =
        new Alarm(
            1L,
            AlarmStatus.SCHEDULED,
            AlarmType.RESERVED,
            AlarmTarget.all(37),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
            LocalDateTime.of(2030, 1, 1, 10, 0),
            null,
            null,
            7L);
    when(repository.findById(1L)).thenReturn(Optional.of(noticeAlarm));

    assertThatThrownBy(() -> service.deleteAlarm(1L)).isInstanceOf(AlarmException.class);
    verify(repository, never()).delete(noticeAlarm);
    verifyNoInteractions(scheduleDeleter);
  }

  @Test
  @DisplayName("예약 발송은 상태값이 COMPLETED여도 지울 때 예약을 함께 지운다")
  void deletesScheduleOfReservedAlarmRegardlessOfStatus() {
    LocalDateTime intendedAt = LocalDateTime.of(2030, 1, 1, 10, 0);
    Alarm reserved =
        new Alarm(
            1L,
            AlarmStatus.COMPLETED,
            AlarmType.RESERVED,
            AlarmTarget.all(37),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.NOTICE),
            intendedAt,
            null,
            null,
            null);
    when(repository.findById(1L)).thenReturn(Optional.of(reserved));

    service.deleteAlarm(1L);

    verify(repository).delete(reserved);
    verify(scheduleDeleter).delete(1L, intendedAt);
  }

  @Test
  @DisplayName("즉시 발송을 지울 때는 예약을 건드리지 않는다")
  void deletesInstantAlarmWithoutSchedule() {
    Alarm instant =
        new Alarm(
            2L,
            AlarmStatus.COMPLETED,
            AlarmType.INSTANT,
            AlarmTarget.all(37),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.NOTICE),
            LocalDateTime.of(2030, 1, 1, 10, 0),
            null,
            null,
            null);
    when(repository.findById(2L)).thenReturn(Optional.of(instant));

    service.deleteAlarm(2L);

    verify(repository).delete(instant);
    verifyNoInteractions(scheduleDeleter);
  }
}
