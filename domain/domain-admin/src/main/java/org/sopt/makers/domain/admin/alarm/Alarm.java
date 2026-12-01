package org.sopt.makers.domain.admin.alarm;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 알림 발송 기록.
 *
 * @param noticeId 공식 공지의 발송이면 공지 ID, 일반 알림이면 null
 */
public record Alarm(
    Long id,
    AlarmStatus status,
    AlarmType type,
    AlarmTarget target,
    AlarmContent content,
    LocalDateTime intendedAt,
    LocalDateTime sendAt,
    LocalDateTime createdAt,
    Long noticeId) {

  public static Alarm instant(AlarmTarget target, AlarmContent content) {
    return new Alarm(
        null,
        AlarmStatus.COMPLETED,
        AlarmType.INSTANT,
        target,
        content,
        LocalDateTime.now(),
        null,
        null,
        null);
  }

  public static Alarm scheduled(
      AlarmTarget target, AlarmContent content, LocalDateTime intendedAt) {
    return new Alarm(
        null,
        AlarmStatus.SCHEDULED,
        AlarmType.RESERVED,
        target,
        content,
        intendedAt,
        null,
        null,
        null);
  }

  public Alarm withTarget(AlarmTarget resolvedTarget) {
    return new Alarm(
        id, status, type, resolvedTarget, content, intendedAt, sendAt, createdAt, noticeId);
  }

  public Alarm withNoticeId(long linkedNoticeId) {
    return new Alarm(
        id, status, type, target, content, intendedAt, sendAt, createdAt, linkedNoticeId);
  }

  public Alarm complete(LocalDateTime successAt) {
    return new Alarm(
        id,
        AlarmStatus.COMPLETED,
        type,
        target,
        content,
        intendedAt,
        successAt,
        createdAt,
        noticeId);
  }

  /** 발송 전 예약 알림의 푸시 문구와 발송 시각을 바꾼다. */
  public Alarm reschedule(AlarmContent newContent, LocalDateTime newIntendedAt) {
    return new Alarm(
        id, status, type, target, newContent, newIntendedAt, sendAt, createdAt, noticeId);
  }

  public boolean isScheduled() {
    return AlarmStatus.SCHEDULED.equals(status);
  }

  public boolean isNoticeAlarm() {
    return Objects.nonNull(noticeId);
  }

  /**
   * 아직 발송되지 않은 예약인지. 상태값(status)이 아니라 예약 발송 여부와 예약 시각으로만 판단한다.
   *
   * <p>상태값은 push의 상태 콜백이 바꾸는 값이다. 콜백이 늦거나 실패해도 예약 시각이 지나면 발송된 것으로 본다.
   */
  public boolean isWaitingToSend(LocalDateTime now) {
    return AlarmType.RESERVED.equals(type) && intendedAt.isAfter(now);
  }

  /** 사용자에게 발송된 알림인지. 즉시 발송이거나 예약 시각이 지난 예약이다. 실패로 기록된 알림은 뺀다. */
  public boolean isSent(LocalDateTime now) {
    return !isWaitingToSend(now) && !AlarmStatus.FAILED.equals(status);
  }

  /** 화면에 보여줄 상태. {@link #isWaitingToSend}와 같은 기준이다. */
  public AlarmStatus statusAt(LocalDateTime now) {
    if (AlarmStatus.FAILED.equals(status)) {
      return AlarmStatus.FAILED;
    }
    return isWaitingToSend(now) ? AlarmStatus.SCHEDULED : AlarmStatus.COMPLETED;
  }
}
