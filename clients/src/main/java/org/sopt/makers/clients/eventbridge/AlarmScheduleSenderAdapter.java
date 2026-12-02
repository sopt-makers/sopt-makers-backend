package org.sopt.makers.clients.eventbridge;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sopt.makers.clients.alarm.AlarmProperty;
import org.sopt.makers.clients.eventbridge.dto.AlarmScheduleEventBridgeBody;
import org.sopt.makers.clients.eventbridge.dto.AlarmScheduleEventBridgeHeader;
import org.sopt.makers.clients.eventbridge.dto.AlarmScheduleEventBridgeRequest;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmSendAction;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.DeleteScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.ResourceNotFoundException;
import software.amazon.awssdk.services.scheduler.model.Target;
import software.amazon.awssdk.services.scheduler.model.UpdateScheduleRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmScheduleSenderAdapter implements AlarmScheduleSenderPort {

  private static final String DATE_FORMAT = "yyyy-MM-dd";
  private static final String SCHEDULE_TIME_FORMAT = "HH-mm";

  private final SchedulerClient schedulerClient;
  private final ObjectMapper objectMapper;
  private final AlarmProperty alarmProperty;
  private final EventBridgeProperty eventBridgeProperty;

  @Override
  public void send(Alarm alarm) {
    try {
      schedulerClient.createSchedule(buildCreateRequest(alarm, buildEventName(alarm)));
    } catch (Exception e) {
      throw new AlarmException(AlarmFailure.FAIL_SCHEDULE_ALARM);
    }
  }

  @Override
  public void reschedule(Alarm alarm, LocalDateTime previousIntendedAt) {
    String newName = buildEventName(alarm);
    String previousName = buildEventName(alarm.id(), previousIntendedAt);
    try {
      if (newName.equals(previousName)) {
        overwrite(alarm, newName);
        return;
      }
      schedulerClient.createSchedule(buildCreateRequest(alarm, newName));
    } catch (Exception e) {
      log.error("예약 알림 재예약 실패. alarmId={}", alarm.id(), e);
      throw new AlarmException(AlarmFailure.FAIL_SCHEDULE_ALARM);
    }
    try {
      schedulerClient.deleteSchedule(DeleteScheduleRequest.builder().name(previousName).build());
    } catch (RuntimeException e) {
      // 옛 예약이 이미 없을 때(ResourceNotFoundException)도 실패로 본다. 호출하는 쪽은 발송 1분 전보다 이를 때만 부르므로,
      // 이때 옛 예약이 없다면 다른 요청이 먼저 바꿨거나 DB와 예약이 어긋난 것이다. 새 예약을 남기면 두 번 발송될 수 있다.
      log.error("옛 예약 삭제 실패, 새 예약을 되돌립니다. alarmId={}, schedule={}", alarm.id(), previousName, e);
      try {
        schedulerClient.deleteSchedule(DeleteScheduleRequest.builder().name(newName).build());
      } catch (RuntimeException rollbackException) {
        log.error("새 예약 되돌리기 실패. 중복 발송 위험이 있습니다. schedule={}", newName, rollbackException);
      }
      throw new AlarmException(AlarmFailure.FAIL_SCHEDULE_ALARM);
    }
  }

  /** 시각이 같으면 같은 이름의 예약을 덮어쓴다. 덮어쓸 예약이 없으면 새로 만든다(호출하는 쪽이 발송 1분 전보다 이를 때만 부른다). */
  private void overwrite(Alarm alarm, String name) throws JacksonException {
    try {
      schedulerClient.updateSchedule(
          UpdateScheduleRequest.builder()
              .name(name)
              .target(buildTarget(buildEventJson(alarm)))
              .scheduleExpression(buildCronExpression(alarm))
              .actionAfterCompletion("DELETE")
              .flexibleTimeWindow(
                  FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
              .build());
    } catch (ResourceNotFoundException e) {
      log.warn("덮어쓸 예약이 없어 새로 만듭니다. schedule={}", name);
      schedulerClient.createSchedule(buildCreateRequest(alarm, name));
    }
  }

  private CreateScheduleRequest buildCreateRequest(Alarm alarm, String name)
      throws JacksonException {
    return CreateScheduleRequest.builder()
        .name(name)
        .target(buildTarget(buildEventJson(alarm)))
        .scheduleExpression(buildCronExpression(alarm))
        .actionAfterCompletion("DELETE")
        .flexibleTimeWindow(FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
        .build();
  }

  private String buildEventName(Alarm alarm) {
    return buildEventName(alarm.id(), alarm.intendedAt());
  }

  private String buildEventName(long alarmId, LocalDateTime scheduleDateTime) {
    String dateData =
        scheduleDateTime.toLocalDate().format(DateTimeFormatter.ofPattern(DATE_FORMAT));
    String timeData =
        scheduleDateTime.toLocalTime().format(DateTimeFormatter.ofPattern(SCHEDULE_TIME_FORMAT));
    return String.format("%s_%s_%d", dateData, timeData, alarmId);
  }

  private String buildCronExpression(Alarm alarm) {
    var utc =
        alarm.intendedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneId.of("UTC"));
    return String.format(
        "cron(%d %d %d %d ? %d)",
        utc.getMinute(), utc.getHour(), utc.getDayOfMonth(), utc.getMonthValue(), utc.getYear());
  }

  private String buildEventJson(Alarm alarm) throws JacksonException {
    AlarmScheduleEventBridgeHeader header =
        AlarmScheduleEventBridgeHeader.builder()
            .alarmId(alarm.id())
            .action(alarm.target().sendAction().getValue())
            .xApiKey(alarmProperty.key())
            .transactionId(UUID.randomUUID().toString())
            .service(alarmProperty.headerService())
            .build();

    // 전체 발송(sendAll)은 push가 토픽으로 보내 userIds를 쓰지 않는다. null로 보내 입력 크기를 줄인다.
    boolean isSendAll = AlarmSendAction.SEND_ALL.equals(alarm.target().sendAction());
    boolean isAppLink = AlarmLinkType.APP.equals(alarm.content().linkType());
    boolean isWebLink = AlarmLinkType.WEB.equals(alarm.content().linkType());
    AlarmScheduleEventBridgeBody body =
        AlarmScheduleEventBridgeBody.builder()
            .userIds(isSendAll ? null : alarm.target().targetIds())
            .title(alarm.content().title())
            .content(alarm.content().content())
            .category(alarm.content().category())
            .deepLink(isAppLink ? alarm.content().linkPath() : null)
            .webLink(isWebLink ? alarm.content().linkPath() : null)
            .noticeId(alarm.noticeId())
            .build();

    AlarmScheduleEventBridgeRequest request = AlarmScheduleEventBridgeRequest.of(header, body);
    return String.format("{\"detail\": %s}", objectMapper.writeValueAsString(request));
  }

  private Target buildTarget(String eventJson) {
    return Target.builder()
        .roleArn(eventBridgeProperty.roleArn())
        .arn(alarmProperty.arn())
        .input(eventJson)
        .build();
  }
}
