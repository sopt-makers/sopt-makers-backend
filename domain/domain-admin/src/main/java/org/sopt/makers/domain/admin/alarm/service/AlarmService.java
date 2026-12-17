package org.sopt.makers.domain.admin.alarm.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlarmService {

  private static final String DATE_FORMAT = "yyyy-MM-dd";
  private static final String TIME_FORMAT = "HH:mm";
  private static final String DATETIME_FORMAT = DATE_FORMAT + " " + TIME_FORMAT;

  private final AlarmRepositoryPort alarmRepositoryPort;
  private final AlarmTargetResolver alarmTargetResolver;
  private final AlarmInstantSenderPort alarmInstantSenderPort;
  private final AlarmScheduleSenderPort alarmScheduleSenderPort;
  private final AlarmScheduleDeleterPort alarmScheduleDeleterPort;
  private final Clock clock;

  @Transactional
  public long sendInstantAlarm(SendInstantAlarmCommand command) {
    rejectOfficialNoticeCategory(command.category());
    AlarmTarget target = command.toTarget();
    AlarmContent content = command.toContent();
    Alarm alarm = Alarm.instant(target, content);

    List<String> resolvedIds = extractTargetIds(alarm.target());
    alarm = alarm.withTarget(alarm.target().withTargetIds(resolvedIds));

    alarmInstantSenderPort.send(alarm);
    alarm = alarm.complete(LocalDateTime.now());
    Alarm saved = alarmRepositoryPort.save(alarm);
    return saved.id();
  }

  @Transactional
  public long sendScheduleAlarm(SendScheduleAlarmCommand command) {
    rejectOfficialNoticeCategory(command.category());
    AlarmTarget target = command.toTarget();
    AlarmContent content = command.toContent();
    LocalDateTime intendedAt = parseDateTime(command.postDate(), command.postTime());
    Alarm alarm = Alarm.scheduled(target, content, intendedAt);

    List<String> resolvedIds = extractTargetIds(alarm.target());
    alarm = alarm.withTarget(alarm.target().withTargetIds(resolvedIds));

    Alarm saved = alarmRepositoryPort.save(alarm);
    alarmScheduleSenderPort.send(saved);
    return saved.id();
  }

  public Alarm getAlarm(long alarmId) {
    return alarmRepositoryPort
        .findById(alarmId)
        .orElseThrow(() -> new AlarmException(AlarmFailure.NOT_FOUND_ALARM));
  }

  public AlarmListResult getAlarms(Integer generation, AlarmStatus status, int page, int size) {
    List<Alarm> alarms = alarmRepositoryPort.findAllOrdered(generation, status, page, size);
    int totalCount = alarmRepositoryPort.count(generation, status);
    return new AlarmListResult(alarms, totalCount);
  }

  @Transactional
  public void deleteAlarm(long alarmId) {
    Alarm alarm =
        alarmRepositoryPort
            .findById(alarmId)
            .orElseThrow(() -> new AlarmException(AlarmFailure.NOT_FOUND_ALARM));
    if (alarm.isNoticeAlarm()) {
      throw new AlarmException(AlarmFailure.NOT_DELETABLE_NOTICE_ALARM);
    }
    // 상태값이 아니라 예약 발송인지로 판단한다. 상태값은 push 콜백이 바꾸는 값이고,
    // 이미 실행돼 사라진 예약은 삭제 어댑터가 성공으로 처리한다.
    boolean reserved = AlarmType.RESERVED.equals(alarm.type());
    alarmRepositoryPort.delete(alarm);
    if (reserved) {
      alarmScheduleDeleterPort.delete(alarmId, alarm.intendedAt());
    }
  }

  @Transactional
  public void updateAlarmStatus(long alarmId, String sendAt) {
    Alarm alarm =
        alarmRepositoryPort
            .findById(alarmId)
            .orElseThrow(() -> new AlarmException(AlarmFailure.NOT_FOUND_ALARM));
    LocalDateTime sendAtDateTime =
        LocalDateTime.parse(sendAt, DateTimeFormatter.ofPattern(DATETIME_FORMAT));
    alarmRepositoryPort.save(alarm.complete(sendAtDateTime));
  }

  /**
   * push가 예약 발송 실패(전원 실패, 토큰 보유 대상 0명, 처리 중 예외)를 알려 올 때 부른다. 받는 조건은 {@link
   * Alarm#canReceiveFailureCallback}이고, 이미 FAILED면 그대로 성공으로 본다(콜백 재시도). FAILED인 공지 발송은 앱 상세가 404이고
   * 리마인드할 수 없다.
   *
   * <p>레거시와 달리 리마인드 기록이 있는 공지는 거절한다(2026-12-17 결정). 예약 시각이 지나면 성공 콜백 전에도 리마인드를 보낼 수 있는데, 그 뒤 첫 발송을
   * FAILED로 바꾸면 목록에 리마인드 횟수가 있는 FAILED 공지가 남고, 리마인드 푸시를 받은 사람은 상세에서 404를 본다. 리마인드 기록은 실제 수신을 뜻하지
   * 않는다(push 즉시 발송은 결과와 관계없이 성공으로 응답한다). 그래서 첫 발송이 0명에게 실패한 경우에도 거절될 수 있고, 이때는 "발송 완료"로 보인다. 예약
   * 시각부터 콜백까지의 짧은 구간에서만 생기며, 거절은 경고 로그로 남긴다.
   *
   * <p>리마인드와 같은 첫 발송 행을 잠가 차례로 처리한다. 잠금을 얻은 뒤 읽는 리마인드 집계에 먼저 끝난 리마인드가 보이는 것은 READ
   * COMMITTED(PostgreSQL 기본값)가 문장마다 새 스냅숏을 쓰기 때문이다. REPEATABLE READ로 바꾸면 이 보장이 깨진다.
   */
  @Transactional
  public void markFailed(long alarmId) {
    Alarm alarm =
        alarmRepositoryPort
            .findByIdForUpdate(alarmId)
            .orElseThrow(() -> new AlarmException(AlarmFailure.NOT_FOUND_ALARM));
    if (!alarm.canReceiveFailureCallback(LocalDateTime.now(clock))) {
      rejectFailureCallback(alarm, "not a passed, uncompleted reservation");
    }
    if (hasReminder(alarm)) {
      rejectFailureCallback(alarm, "notice already reminded");
    }
    alarmRepositoryPort.save(alarm.fail());
  }

  /** push는 거절 응답을 로그만 남기므로, 실패한 예약이 "발송 완료"로 묻히는지 여기서 추적한다. */
  private static void rejectFailureCallback(Alarm alarm, String reason) {
    log.warn(
        "Rejected schedule failure callback: alarmId={}, type={}, status={}, intendedAt={}, noticeId={}, reason={}",
        alarm.id(),
        alarm.type(),
        alarm.status(),
        alarm.intendedAt(),
        alarm.noticeId(),
        reason);
    throw new AlarmException(AlarmFailure.INVALID_ALARM_FAILURE_CALLBACK);
  }

  private boolean hasReminder(Alarm alarm) {
    return alarm.isNoticeAlarm()
        && alarmRepositoryPort
            .findReminderSummaries(List.of(alarm.noticeId()))
            .containsKey(alarm.noticeId());
  }

  private List<String> extractTargetIds(AlarmTarget target) {
    return alarmTargetResolver.resolveTargetIds(target, target.generation());
  }

  /** 일반 알림으로 공식 공지 카테고리를 보내면 noticeId가 없는 공식 공지가 생겨 앱에서 열 수 없다. */
  private static void rejectOfficialNoticeCategory(AlarmCategory category) {
    if (AlarmCategory.OFFICIAL_NOTICE.equals(category)) {
      throw new AlarmException(AlarmFailure.INVALID_OFFICIAL_NOTICE_CATEGORY);
    }
  }

  private LocalDateTime parseDateTime(String date, String time) {
    try {
      LocalDate localDate = LocalDate.parse(date, DateTimeFormatter.ofPattern(DATE_FORMAT));
      LocalTime localTime = LocalTime.parse(time, DateTimeFormatter.ofPattern(TIME_FORMAT));
      return LocalDateTime.of(localDate, localTime);
    } catch (Exception e) {
      throw new AlarmException(AlarmFailure.INVALID_SCHEDULE_ALARM_FORMAT);
    }
  }

  public record SendInstantAlarmCommand(
      String title,
      String content,
      AlarmCategory category,
      AlarmTargetType targetType,
      AlarmTargetPart part,
      Integer createdGeneration,
      List<String> targetList,
      AlarmLinkType linkType,
      String link) {

    public AlarmTarget toTarget() {
      return switch (targetType) {
        case ALL ->
            AlarmTargetPart.ALL.equals(part)
                ? AlarmTarget.all(createdGeneration)
                : AlarmTarget.partialForAll(createdGeneration, part, targetList);
        case ACTIVE -> AlarmTarget.partialForActive(createdGeneration, part, targetList);
        case CSV -> AlarmTarget.partialForCsv(createdGeneration, targetList);
      };
    }

    public AlarmContent toContent() {
      return switch (linkType) {
        case WEB -> AlarmContent.withWebLink(title, content, category, link);
        case APP -> AlarmContent.withAppLink(title, content, category, link);
        case NONE -> AlarmContent.withoutLink(title, content, category);
      };
    }
  }

  public record SendScheduleAlarmCommand(
      String title,
      String content,
      AlarmCategory category,
      AlarmTargetType targetType,
      List<String> targetList,
      AlarmTargetPart part,
      Integer createdGeneration,
      AlarmLinkType linkType,
      String link,
      String postDate,
      String postTime) {

    public AlarmTarget toTarget() {
      return switch (targetType) {
        case ALL ->
            AlarmTargetPart.ALL.equals(part)
                ? AlarmTarget.all(createdGeneration)
                : AlarmTarget.partialForAll(createdGeneration, part, targetList);
        case ACTIVE -> AlarmTarget.partialForActive(createdGeneration, part, targetList);
        case CSV -> AlarmTarget.partialForCsv(createdGeneration, targetList);
      };
    }

    public AlarmContent toContent() {
      return switch (linkType) {
        case WEB -> AlarmContent.withWebLink(title, content, category, link);
        case APP -> AlarmContent.withAppLink(title, content, category, link);
        case NONE -> AlarmContent.withoutLink(title, content, category);
      };
    }
  }

  public record AlarmListResult(List<Alarm> alarms, int totalCount) {}
}
