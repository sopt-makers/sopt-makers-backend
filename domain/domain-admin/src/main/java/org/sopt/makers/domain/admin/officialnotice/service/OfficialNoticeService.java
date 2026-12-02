package org.sopt.makers.domain.admin.officialnotice.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmTargetResolver;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 임원진 공식 공지. 공지(본문·이미지)와 발송(alarms)을 함께 다룬다. 레거시 operation의 공지 API와 같은 동작이다.
 *
 * <p>외부 호출(push, EventBridge)은 기존 알림과 같이 트랜잭션 안에서 하고, 호출이 실패하면 DB 변경을 롤백한다. 외부 호출 전에 DB 변경을 먼저
 * 반영한다(즉시 발송은 push 뒤에 발송 완료 기록을 한 번 더 저장한다). 외부 호출이 성공한 뒤 커밋이 실패하거나, 실패로 보인 호출이 실제로는 처리된 경우에는 DB와
 * 외부 상태가 어긋날 수 있다. 커밋된 작업만 재시도하는 방식(아웃박스)은 이 서비스 범위 밖이다.
 *
 * <p>검증은 싼 것부터 한다. S3를 부르는 이미지 검사는 마지막에 한다.
 */
@Service
@Transactional(readOnly = true)
public class OfficialNoticeService {

  /**
   * 알림 예약과 같은 형식(yyyy-MM-dd, HH:mm)이지만 STRICT로 해석한다. 기본(SMART)은 2027-02-30을 02-28로 바꿔 다른 날짜에 예약한다.
   */
  private static final DateTimeFormatter DATE_FORMATTER =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private static final DateTimeFormatter TIME_FORMATTER =
      DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

  /** 발송 직전에는 예약 변경이 EventBridge 실행과 겹칠 수 있어 수정·삭제를 막는다. */
  private static final long LOCKED_MINUTES_BEFORE_SEND = 1;

  /** 푸시 본문 최대 길이(코드포인트). 커뮤니티·질문 알림의 CONTENT_MAX_LENGTH와 같다. */
  static final int PUSH_CONTENT_MAX_LENGTH = 100;

  private static final String ELLIPSIS = "...";

  private final OfficialNoticeRepositoryPort noticeRepositoryPort;
  private final OfficialNoticeImageService noticeImageService;
  private final AlarmRepositoryPort alarmRepositoryPort;
  private final AlarmTargetResolver alarmTargetResolver;
  private final AlarmInstantSenderPort alarmInstantSenderPort;
  private final AlarmScheduleSenderPort alarmScheduleSenderPort;
  private final AlarmScheduleDeleterPort alarmScheduleDeleterPort;
  private final Clock clock;
  private final int currentGeneration;

  public OfficialNoticeService(
      OfficialNoticeRepositoryPort noticeRepositoryPort,
      OfficialNoticeImageService noticeImageService,
      AlarmRepositoryPort alarmRepositoryPort,
      AlarmTargetResolver alarmTargetResolver,
      AlarmInstantSenderPort alarmInstantSenderPort,
      AlarmScheduleSenderPort alarmScheduleSenderPort,
      AlarmScheduleDeleterPort alarmScheduleDeleterPort,
      Clock clock,
      @Value("${sopt.current.generation}") int currentGeneration) {
    this.noticeRepositoryPort = noticeRepositoryPort;
    this.noticeImageService = noticeImageService;
    this.alarmRepositoryPort = alarmRepositoryPort;
    this.alarmTargetResolver = alarmTargetResolver;
    this.alarmInstantSenderPort = alarmInstantSenderPort;
    this.alarmScheduleSenderPort = alarmScheduleSenderPort;
    this.alarmScheduleDeleterPort = alarmScheduleDeleterPort;
    this.clock = clock;
    this.currentGeneration = currentGeneration;
  }

  /** 공지를 만들고 즉시 발송하거나 예약한다. 반환값은 공지 ID다. */
  @Transactional
  public long createNotice(CreateNoticeCommand command) {
    validateTarget(command);
    LocalDateTime now = LocalDateTime.now(clock);
    LocalDateTime intendedAt =
        command.isReserved()
            ? requireSchedulable(
                parseSchedule(command.postDate(), command.postTime())
                    .orElseThrow(
                        () ->
                            new OfficialNoticeException(
                                OfficialNoticeFailure.INVALID_NOTICE_SEND_TYPE)),
                now)
            : null;
    noticeImageService.validate(command.imageUrls(), Set.of());

    OfficialNotice notice =
        noticeRepositoryPort.save(
            OfficialNotice.create(
                command.title(),
                command.content(),
                command.linkType(),
                command.link(),
                command.imageUrls()));

    AlarmTarget target = command.toTarget(currentGeneration);
    target = target.withTargetIds(alarmTargetResolver.resolveTargetIds(target, currentGeneration));
    AlarmContent pushContent = toPushContent(notice);

    if (command.isReserved()) {
      Alarm alarm =
          alarmRepositoryPort.save(
              Alarm.scheduled(target, pushContent, intendedAt).withNoticeId(notice.id()));
      alarmScheduleSenderPort.send(alarm);
    } else {
      // 발송 정보를 먼저 저장한다. 저장이 실패하면 푸시가 나가지 않는다.
      Alarm alarm =
          alarmRepositoryPort.save(Alarm.instant(target, pushContent).withNoticeId(notice.id()));
      alarmInstantSenderPort.send(alarm);
      alarmRepositoryPort.save(alarm.complete(LocalDateTime.now(clock)));
    }
    return notice.id();
  }

  /** status는 조회 시각 기준이다. 예약 시각이 지난 예약은 상태 콜백이 없어도 COMPLETED로 준다. */
  public NoticeView getNotice(long noticeId) {
    OfficialNotice notice = findNotice(noticeId);
    return NoticeView.of(notice, findAlarm(noticeId), LocalDateTime.now(clock));
  }

  public NoticeListResult getNotices(Integer generation, AlarmStatus status, int page, int size) {
    LocalDateTime now = LocalDateTime.now(clock);
    List<NoticeView> notices =
        noticeRepositoryPort.findAllWithAlarm(generation, status, now, page, size).stream()
            .map(row -> NoticeView.of(row.notice(), row.alarm(), now))
            .toList();
    return new NoticeListResult(notices, noticeRepositoryPort.count(generation, status, now));
  }

  /** 발송 대상은 바꿀 수 없다. 발송 전이면 본문·이미지·링크와 함께 푸시 문구와 발송 일시도 바꾸고 예약을 다시 잡는다. 발송 후면 본문·이미지·링크만 바꾼다. */
  @Transactional
  public void updateNotice(long noticeId, UpdateNoticeCommand command) {
    // 발송 정보를 먼저 잠근다. 같은 공지를 동시에 바꾸는 요청은 여기서 차례를 기다린다.
    Alarm alarm = findAlarmForUpdate(noticeId);
    OfficialNotice notice = findNotice(noticeId);
    LocalDateTime now = LocalDateTime.now(clock);
    rejectIfSendingSoon(alarm, now);
    // 수정 폼이 기존 일시를 그대로 보내도 변경으로 보지 않는다. 즉시 발송은 intendedAt에 초가 있어 분 단위로 비교한다.
    Optional<LocalDateTime> requestedAt = parseSchedule(command.postDate(), command.postTime());
    boolean scheduleChanged =
        requestedAt
            .filter(at -> !at.equals(alarm.intendedAt().truncatedTo(ChronoUnit.MINUTES)))
            .isPresent();

    OfficialNotice updated =
        notice.update(
            command.title(),
            command.content(),
            command.linkType(),
            command.link(),
            command.imageUrls(),
            now);

    if (!alarm.isWaitingToSend(now)) {
      if (scheduleChanged) {
        throw new OfficialNoticeException(OfficialNoticeFailure.NOTICE_ALREADY_SENT);
      }
      noticeImageService.validate(command.imageUrls(), notice.imageUrls());
      // 발송 후에는 공지 본문만 바꾼다. 이미 나간 푸시 문구(alarms)는 그대로 둔다.
      noticeRepositoryPort.save(updated);
      return;
    }

    LocalDateTime previousIntendedAt = alarm.intendedAt();
    LocalDateTime intendedAt =
        scheduleChanged ? requireSchedulable(requestedAt.get(), now) : previousIntendedAt;
    noticeImageService.validate(command.imageUrls(), notice.imageUrls());
    noticeRepositoryPort.save(updated);
    Alarm rescheduled =
        alarmRepositoryPort.save(alarm.reschedule(toPushContent(updated), intendedAt));
    alarmScheduleSenderPort.reschedule(rescheduled, previousIntendedAt);
  }

  /** 공지는 소프트 삭제한다. 발송 전이면 나간 기록이 없으므로 발송 정보와 예약을 지운다. 발송 후면 발송 정보를 이력으로 남긴다. */
  @Transactional
  public void deleteNotice(long noticeId) {
    // 발송 정보를 먼저 잠근다. 같은 공지를 동시에 바꾸는 요청은 여기서 차례를 기다린다.
    Alarm alarm = findAlarmForUpdate(noticeId);
    OfficialNotice notice = findNotice(noticeId);
    LocalDateTime now = LocalDateTime.now(clock);
    rejectIfSendingSoon(alarm, now);

    noticeRepositoryPort.save(notice.delete(now));
    if (alarm.isWaitingToSend(now)) {
      alarmRepositoryPort.delete(alarm);
      alarmScheduleDeleterPort.delete(alarm.id(), alarm.intendedAt());
    }
  }

  /** 발송까지 1분 이하가 남은 예약은 수정·삭제를 막는다. 이때 발송 후로 보고 본문만 바꾸면 곧 나갈 푸시에 옛 문구가 남는다. */
  private static void rejectIfSendingSoon(Alarm alarm, LocalDateTime now) {
    if (alarm.isWaitingToSend(now)
        && !alarm.isWaitingToSend(now.plusMinutes(LOCKED_MINUTES_BEFORE_SEND))) {
      throw new OfficialNoticeException(OfficialNoticeFailure.NOTICE_SENDING_SOON);
    }
  }

  private OfficialNotice findNotice(long noticeId) {
    return noticeRepositoryPort
        .findActiveById(noticeId)
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
  }

  private Alarm findAlarmForUpdate(long noticeId) {
    return alarmRepositoryPort
        .findByNoticeIdForUpdate(noticeId)
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
  }

  private Alarm findAlarm(long noticeId) {
    return alarmRepositoryPort
        .findByNoticeId(noticeId)
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
  }

  /** 푸시 문구는 공지 제목과 본문 앞부분으로 채운다. 카테고리는 공식 공지(OFFICIAL_NOTICE)다. */
  private static AlarmContent toPushContent(OfficialNotice notice) {
    String pushBody = abbreviateForPush(notice.content());
    return switch (notice.linkType()) {
      case WEB ->
          AlarmContent.withWebLink(
              notice.title(), pushBody, AlarmCategory.OFFICIAL_NOTICE, notice.linkPath());
      case APP ->
          AlarmContent.withAppLink(
              notice.title(), pushBody, AlarmCategory.OFFICIAL_NOTICE, notice.linkPath());
      case NONE ->
          AlarmContent.withoutLink(notice.title(), pushBody, AlarmCategory.OFFICIAL_NOTICE);
    };
  }

  /**
   * 넘으면 앞 97자 + "...". APNs·FCM 페이로드 한도(약 4KB)를 넘으면 전원에게 발송이 실패할 수 있다. 이모지처럼 두 char로 된 문자가 반으로 잘리지
   * 않게 코드포인트 단위로 센다.
   */
  static String abbreviateForPush(String content) {
    if (content.codePointCount(0, content.length()) <= PUSH_CONTENT_MAX_LENGTH) {
      return content;
    }
    int end = content.offsetByCodePoints(0, PUSH_CONTENT_MAX_LENGTH - ELLIPSIS.length());
    return content.substring(0, end) + ELLIPSIS;
  }

  /** 일시 필드가 둘 다 없으면 empty, 하나만 있으면 거절한다. */
  private static Optional<LocalDateTime> parseSchedule(String postDate, String postTime) {
    if (Objects.isNull(postDate) && Objects.isNull(postTime)) {
      return Optional.empty();
    }
    if (Objects.isNull(postDate) || Objects.isNull(postTime)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_SEND_TYPE);
    }
    try {
      return Optional.of(
          LocalDateTime.of(
              LocalDate.parse(postDate, DATE_FORMATTER),
              LocalTime.parse(postTime, TIME_FORMATTER)));
    } catch (DateTimeParseException e) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_FORMAT);
    }
  }

  /**
   * 예약 시각은 발송 직전 잠금 구간(1분) 뒤여야 한다. 더 가까우면 EventBridge 생성이 끝날 때 cron 시각이 지나 발송되지 않을 수 있고, 만들자마자 잠금
   * 구간에 들어간다.
   */
  private static LocalDateTime requireSchedulable(LocalDateTime intendedAt, LocalDateTime now) {
    if (!intendedAt.isAfter(now.plusMinutes(LOCKED_MINUTES_BEFORE_SEND))) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME);
    }
    return intendedAt;
  }

  /** CSV는 대상이 있어야 하고, 전체 발송(ALL)은 파트와 관계없이 전원에게 나가므로 파트를 지정하면 거절한다. */
  private static void validateTarget(CreateNoticeCommand command) {
    boolean emptyCsv =
        command.targetType() == AlarmTargetType.CSV
            && (Objects.isNull(command.targetList()) || command.targetList().isEmpty());
    boolean partForAll =
        command.targetType() == AlarmTargetType.ALL
            && Objects.nonNull(command.part())
            && command.part() != AlarmTargetPart.ALL;
    if (emptyCsv || partForAll) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_TARGET);
    }
  }

  /**
   * @param createdGeneration 목록 표시·기수 필터용. 비우면 현재 기수. 활동 회원(ACTIVE) 대상은 이 값과 관계없이 현재 기수로 계산한다
   */
  public record CreateNoticeCommand(
      AlarmType sendType,
      String title,
      String content,
      AlarmTargetType targetType,
      AlarmTargetPart part,
      Integer createdGeneration,
      List<String> targetList,
      AlarmLinkType linkType,
      String link,
      List<String> imageUrls,
      String postDate,
      String postTime) {

    public boolean isReserved() {
      return AlarmType.RESERVED.equals(sendType);
    }

    AlarmTarget toTarget(int currentGeneration) {
      int generation = Objects.nonNull(createdGeneration) ? createdGeneration : currentGeneration;
      return switch (targetType) {
        case ALL -> AlarmTarget.all(generation);
        case ACTIVE ->
            AlarmTarget.partialForActive(
                generation, Objects.nonNull(part) ? part : AlarmTargetPart.ALL, null);
        case CSV -> AlarmTarget.partialForCsv(generation, targetList);
      };
    }
  }

  public record UpdateNoticeCommand(
      String title,
      String content,
      AlarmLinkType linkType,
      String link,
      List<String> imageUrls,
      String postDate,
      String postTime) {}

  /**
   * @param status 조회 시각 기준 상태
   */
  public record NoticeView(OfficialNotice notice, Alarm alarm, AlarmStatus status) {

    static NoticeView of(OfficialNotice notice, Alarm alarm, LocalDateTime now) {
      return new NoticeView(notice, alarm, alarm.statusAt(now));
    }
  }

  public record NoticeListResult(List<NoticeView> notices, int totalCount) {}
}
