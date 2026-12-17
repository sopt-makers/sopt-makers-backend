package org.sopt.makers.domain.admin.alarm;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 알림 발송 기록.
 *
 * @param noticeId 공식 공지의 발송이면 공지 ID, 일반 알림이면 null
 * @param isReminder 공식 공지의 리마인드 발송이면 true. 첫 발송은 공지당 하나이고(alarms.notice_id 부분 UNIQUE는 리마인드가 아닌 행만
 *     본다), 리마인드는 같은 공지에 여러 행으로 쌓인다. 공지의 발송 상태·수정·삭제는 첫 발송만 기준으로 한다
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
    Long noticeId,
    boolean isReminder) {

  /** 리마인드가 아닌 발송. */
  public Alarm(
      Long id,
      AlarmStatus status,
      AlarmType type,
      AlarmTarget target,
      AlarmContent content,
      LocalDateTime intendedAt,
      LocalDateTime sendAt,
      LocalDateTime createdAt,
      Long noticeId) {
    this(id, status, type, target, content, intendedAt, sendAt, createdAt, noticeId, false);
  }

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

  /**
   * 발송된 공지의 리마인드. 첫 발송과 같은 대상에게 즉시 보낸다. 대상은 첫 발송 때 풀어 둔 targets를 그대로 쓴다(다시 계산하지 않는다). 다시 계산하면 그 사이
   * 들어온 회원이 푸시만 받고 상세는 404가 된다.
   */
  public static Alarm noticeReminder(
      Alarm firstSend, AlarmContent content, LocalDateTime remindedAt) {
    return new Alarm(
        null,
        AlarmStatus.COMPLETED,
        AlarmType.INSTANT,
        firstSend.target(),
        content,
        remindedAt,
        null,
        null,
        firstSend.noticeId(),
        true);
  }

  public Alarm withTarget(AlarmTarget resolvedTarget) {
    return new Alarm(
        id,
        status,
        type,
        resolvedTarget,
        content,
        intendedAt,
        sendAt,
        createdAt,
        noticeId,
        isReminder);
  }

  public Alarm withNoticeId(long linkedNoticeId) {
    return new Alarm(
        id,
        status,
        type,
        target,
        content,
        intendedAt,
        sendAt,
        createdAt,
        linkedNoticeId,
        isReminder);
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
        noticeId,
        isReminder);
  }

  /** push가 예약 발송 실패를 알려 왔을 때. 이미 FAILED여도 그대로 둔다. 먼저 {@link #canReceiveFailureCallback}을 본다. */
  public Alarm fail() {
    return new Alarm(
        id,
        AlarmStatus.FAILED,
        type,
        target,
        content,
        intendedAt,
        sendAt,
        createdAt,
        noticeId,
        isReminder);
  }

  /** 발송 전 예약 알림의 푸시 문구와 발송 시각을 바꾼다. */
  public Alarm reschedule(AlarmContent newContent, LocalDateTime newIntendedAt) {
    return new Alarm(
        id,
        status,
        type,
        target,
        newContent,
        newIntendedAt,
        sendAt,
        createdAt,
        noticeId,
        isReminder);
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

  /**
   * 예약 발송 실패 콜백을 받을 수 있는 알림인지. push는 예약 발송을 실행한 뒤 성공·실패 콜백 중 하나만 보낸다.
   *
   * <ul>
   *   <li>예약 발송이고 리마인드가 아니다. 즉시 발송·리마인드는 실패하면 요청 안에서 롤백된다
   *   <li>예약 시각이 지났다. 아직 나가지 않은 발송이 실패할 수는 없다
   *   <li>성공 콜백(COMPLETED)을 받지 않았다
   * </ul>
   *
   * <p>콜백 경로는 인증 없이 열려 있어, 이 조건으로 발송된 알림을 임의로 FAILED(공지면 앱 상세 404)로 바꾸는 것을 줄인다. 이미 FAILED면 true다(콜백
   * 재시도). 레거시 operation의 {@code Alarm.canReceiveFailureCallback}과 같다.
   */
  public boolean canReceiveFailureCallback(LocalDateTime now) {
    return AlarmType.RESERVED.equals(type)
        && !isReminder
        && !intendedAt.isAfter(now)
        && !AlarmStatus.COMPLETED.equals(status);
  }

  /** 화면에 보여줄 상태. {@link #isWaitingToSend}와 같은 기준이다. */
  public AlarmStatus statusAt(LocalDateTime now) {
    if (AlarmStatus.FAILED.equals(status)) {
      return AlarmStatus.FAILED;
    }
    return isWaitingToSend(now) ? AlarmStatus.SCHEDULED : AlarmStatus.COMPLETED;
  }
}
