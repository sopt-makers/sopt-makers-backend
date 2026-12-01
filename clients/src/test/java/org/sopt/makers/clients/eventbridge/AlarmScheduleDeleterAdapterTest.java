package org.sopt.makers.clients.eventbridge;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.DeleteScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.ResourceNotFoundException;

class AlarmScheduleDeleterAdapterTest {

  private static final LocalDateTime AT = LocalDateTime.of(2030, 1, 1, 10, 0);

  private final SchedulerClient schedulerClient = mock(SchedulerClient.class);
  private final AlarmScheduleDeleterAdapter adapter =
      new AlarmScheduleDeleterAdapter(schedulerClient);

  @Test
  @DisplayName("지울 예약이 이미 없으면 성공으로 본다")
  void treatsMissingScheduleAsDeleted() {
    doThrow(ResourceNotFoundException.builder().message("gone").build())
        .when(schedulerClient)
        .deleteSchedule(any(DeleteScheduleRequest.class));

    assertThatCode(() -> adapter.delete(20L, AT)).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("그 밖의 실패는 예외로 알린다")
  void failsOnOtherErrors() {
    doThrow(new RuntimeException("down"))
        .when(schedulerClient)
        .deleteSchedule(any(DeleteScheduleRequest.class));

    assertThatThrownBy(() -> adapter.delete(20L, AT)).isInstanceOf(AlarmException.class);
  }
}
