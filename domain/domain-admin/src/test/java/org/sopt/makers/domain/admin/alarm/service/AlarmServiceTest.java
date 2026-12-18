package org.sopt.makers.domain.admin.alarm.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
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
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmService.SendInstantAlarmCommand;
import org.sopt.makers.domain.admin.alarm.service.AlarmService.SendScheduleAlarmCommand;

class AlarmServiceTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final AlarmContent NOTICE_PUSH =
      AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE);

  private final AlarmRepositoryPort repository = mock(AlarmRepositoryPort.class);
  private final AlarmTargetResolver resolver = mock(AlarmTargetResolver.class);
  private final AlarmInstantSenderPort instantSender = mock(AlarmInstantSenderPort.class);
  private final AlarmScheduleSenderPort scheduleSender = mock(AlarmScheduleSenderPort.class);
  private final AlarmScheduleDeleterPort scheduleDeleter = mock(AlarmScheduleDeleterPort.class);
  private final AlarmService service =
      new AlarmService(
          repository,
          resolver,
          instantSender,
          scheduleSender,
          scheduleDeleter,
          Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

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

  @Test
  @DisplayName("예약 시각이 지난 예약 발송의 실패 콜백을 받으면 FAILED로 저장한다")
  void marksFailed() {
    Alarm alarm = passedReservation(7L);
    when(repository.findByIdForUpdate(3L)).thenReturn(Optional.of(alarm));
    when(repository.findReminderSummaries(List.of(7L))).thenReturn(Map.of());

    service.markFailed(3L);

    verify(repository).save(alarm.fail());
  }

  @Test
  @DisplayName("일반 예약 알림은 리마인드를 조회하지 않고 FAILED로 저장한다")
  void marksGeneralAlarmFailed() {
    Alarm alarm = passedReservation(null);
    when(repository.findByIdForUpdate(3L)).thenReturn(Optional.of(alarm));

    service.markFailed(3L);

    verify(repository).save(alarm.fail());
    verify(repository, never()).findReminderSummaries(any());
  }

  @Test
  @DisplayName("리마인드가 이미 나간 공지의 첫 발송은 실패로 바꾸지 않는다")
  void rejectsFailureAfterReminder() {
    when(repository.findByIdForUpdate(3L)).thenReturn(Optional.of(passedReservation(7L)));
    when(repository.findReminderSummaries(List.of(7L)))
        .thenReturn(Map.of(7L, new NoticeReminderSummary(1, NOW)));

    assertThatThrownBy(() -> service.markFailed(3L))
        .isInstanceOf(AlarmException.class)
        .extracting("error")
        .isEqualTo(AlarmFailure.INVALID_ALARM_FAILURE_CALLBACK);
    verify(repository, never()).save(any());
  }

  @Test
  @DisplayName("성공 콜백을 받은 예약은 실패로 바꾸지 않는다")
  void rejectsFailureAfterSuccess() {
    when(repository.findByIdForUpdate(3L))
        .thenReturn(Optional.of(passedReservation(7L).complete(NOW)));

    assertThatThrownBy(() -> service.markFailed(3L))
        .isInstanceOf(AlarmException.class)
        .extracting("error")
        .isEqualTo(AlarmFailure.INVALID_ALARM_FAILURE_CALLBACK);
    verify(repository, never()).save(any());
  }

  @Test
  @DisplayName("없는 알림의 실패 콜백은 404다")
  void rejectsFailureOfMissingAlarm() {
    when(repository.findByIdForUpdate(3L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.markFailed(3L))
        .isInstanceOf(AlarmException.class)
        .extracting("error")
        .isEqualTo(AlarmFailure.NOT_FOUND_ALARM);
  }

  private static Alarm passedReservation(Long noticeId) {
    return new Alarm(
        3L,
        AlarmStatus.SCHEDULED,
        AlarmType.RESERVED,
        AlarmTarget.all(37),
        NOTICE_PUSH,
        NOW.minusMinutes(1),
        null,
        null,
        noticeId);
  }
}
