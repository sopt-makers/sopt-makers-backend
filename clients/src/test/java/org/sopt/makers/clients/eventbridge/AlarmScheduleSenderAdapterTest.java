package org.sopt.makers.clients.eventbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.sopt.makers.clients.alarm.AlarmProperty;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.DeleteScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.ResourceNotFoundException;
import software.amazon.awssdk.services.scheduler.model.UpdateScheduleRequest;
import tools.jackson.databind.json.JsonMapper;

/** 공지 수정이 쓰는 재예약. 스케줄 이름이 "날짜_시각_alarmId"라 시각이 바뀌면 다른 스케줄이 된다. */
class AlarmScheduleSenderAdapterTest {

  private static final LocalDateTime PREVIOUS = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final String PREVIOUS_NAME = "2030-01-01_10-00_20";
  private static final LocalDateTime NEXT = LocalDateTime.of(2030, 1, 1, 12, 30);
  private static final String NEXT_NAME = "2030-01-01_12-30_20";

  private final SchedulerClient schedulerClient = mock(SchedulerClient.class);
  private final AlarmScheduleSenderAdapter adapter =
      new AlarmScheduleSenderAdapter(
          schedulerClient,
          JsonMapper.builder().build(),
          new AlarmProperty("url", "key", "arn", "operation", "app"),
          new EventBridgeProperty("role", "ap-northeast-2"));

  @Test
  @DisplayName("예약 입력에 noticeId를 싣고, 전체 발송에는 사용자 ID 목록을 싣지 않는다")
  void sendIncludesNoticeId() {
    adapter.send(alarmAt(PREVIOUS, AlarmTarget.all(37)));

    ArgumentCaptor<CreateScheduleRequest> created =
        ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(schedulerClient).createSchedule(created.capture());
    String input = created.getValue().target().input();
    assertThat(created.getValue().name()).isEqualTo(PREVIOUS_NAME);
    assertThat(input).contains("\"noticeId\":7").contains("\"category\":\"OFFICIAL_NOTICE\"");
    assertThat(input).doesNotContain("\"userIds\":[");
  }

  @Test
  @DisplayName("대상 발송은 사용자 ID 목록을 싣는다")
  void sendIncludesUserIdsForTargets() {
    adapter.send(alarmAt(PREVIOUS, AlarmTarget.partialForCsv(37, List.of("1"))));

    ArgumentCaptor<CreateScheduleRequest> created =
        ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(schedulerClient).createSchedule(created.capture());
    assertThat(created.getValue().target().input()).contains("\"userIds\":[\"1\"]");
  }

  @Test
  @DisplayName("시각이 같으면 같은 스케줄을 덮어쓴다")
  void overwritesSameSchedule() {
    adapter.reschedule(alarmAt(PREVIOUS, AlarmTarget.all(37)), PREVIOUS);

    verify(schedulerClient)
        .updateSchedule(argThat((UpdateScheduleRequest r) -> r.name().equals(PREVIOUS_NAME)));
    verify(schedulerClient, never()).createSchedule(any(CreateScheduleRequest.class));
    verify(schedulerClient, never()).deleteSchedule(any(DeleteScheduleRequest.class));
  }

  @Test
  @DisplayName("덮어쓸 스케줄이 없으면 새로 만든다")
  void createsWhenNothingToOverwrite() {
    doThrow(ResourceNotFoundException.builder().message("gone").build())
        .when(schedulerClient)
        .updateSchedule(any(UpdateScheduleRequest.class));

    adapter.reschedule(alarmAt(PREVIOUS, AlarmTarget.all(37)), PREVIOUS);

    verify(schedulerClient)
        .createSchedule(argThat((CreateScheduleRequest r) -> r.name().equals(PREVIOUS_NAME)));
  }

  @Test
  @DisplayName("시각이 바뀌면 새 스케줄을 만든 뒤 옛 스케줄을 지운다")
  void createsNewThenDeletesPrevious() {
    adapter.reschedule(alarmAt(NEXT, AlarmTarget.all(37)), PREVIOUS);

    InOrder order = inOrder(schedulerClient);
    order
        .verify(schedulerClient)
        .createSchedule(argThat((CreateScheduleRequest r) -> r.name().equals(NEXT_NAME)));
    order
        .verify(schedulerClient)
        .deleteSchedule(argThat((DeleteScheduleRequest r) -> r.name().equals(PREVIOUS_NAME)));
  }

  @Test
  @DisplayName("옛 스케줄 삭제가 실패하면 새 스케줄을 되돌려 두 번 발송되지 않게 한다")
  void rollsBackNewScheduleWhenDeleteFails() {
    doThrow(new RuntimeException("scheduler down"))
        .when(schedulerClient)
        .deleteSchedule(
            argThat((DeleteScheduleRequest r) -> r != null && r.name().equals(PREVIOUS_NAME)));

    assertThatThrownBy(() -> adapter.reschedule(alarmAt(NEXT, AlarmTarget.all(37)), PREVIOUS))
        .isInstanceOf(AlarmException.class);
    verify(schedulerClient)
        .deleteSchedule(argThat((DeleteScheduleRequest r) -> r.name().equals(NEXT_NAME)));
  }

  @Test
  @DisplayName("옛 스케줄이 이미 없으면 다른 요청이 먼저 바꾼 것으로 보고 새 스케줄을 되돌린 뒤 실패한다")
  void rollsBackWhenPreviousIsGone() {
    doThrow(ResourceNotFoundException.builder().message("gone").build())
        .when(schedulerClient)
        .deleteSchedule(
            argThat((DeleteScheduleRequest r) -> r != null && r.name().equals(PREVIOUS_NAME)));

    assertThatThrownBy(() -> adapter.reschedule(alarmAt(NEXT, AlarmTarget.all(37)), PREVIOUS))
        .isInstanceOf(AlarmException.class);
    verify(schedulerClient)
        .deleteSchedule(argThat((DeleteScheduleRequest r) -> r.name().equals(NEXT_NAME)));
  }

  @Test
  @DisplayName("일반 알림 예약에는 noticeId 필드를 싣지 않는다")
  void omitsNoticeIdForGeneralAlarm() {
    adapter.send(
        new Alarm(
            21L,
            AlarmStatus.SCHEDULED,
            AlarmType.RESERVED,
            AlarmTarget.partialForCsv(37, List.of("1")),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.NOTICE),
            PREVIOUS,
            null,
            null,
            null));

    ArgumentCaptor<CreateScheduleRequest> created =
        ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(schedulerClient).createSchedule(created.capture());
    assertThat(created.getValue().target().input()).doesNotContain("noticeId");
  }

  @Test
  @DisplayName("새 스케줄 생성이 실패하면 옛 스케줄은 건드리지 않는다")
  void keepsPreviousWhenCreateFails() {
    doThrow(new RuntimeException("scheduler down"))
        .when(schedulerClient)
        .createSchedule(any(CreateScheduleRequest.class));

    assertThatThrownBy(() -> adapter.reschedule(alarmAt(NEXT, AlarmTarget.all(37)), PREVIOUS))
        .isInstanceOf(AlarmException.class);
    verify(schedulerClient, never()).deleteSchedule(any(DeleteScheduleRequest.class));
  }

  private static Alarm alarmAt(LocalDateTime intendedAt, AlarmTarget target) {
    return new Alarm(
        20L,
        AlarmStatus.SCHEDULED,
        AlarmType.RESERVED,
        target,
        AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
        intendedAt,
        null,
        null,
        7L);
  }
}
