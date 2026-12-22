package org.sopt.makers.domain.admin.officialnotice.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmTargetResolver;
import org.sopt.makers.domain.admin.auth.AdminAccount;
import org.sopt.makers.domain.admin.auth.port.AdminAccountRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.OfficialNoticeWithAlarm;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeReadCountPort;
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

  /** 리마인드 푸시 제목 앞에 붙인다. */
  static final String REMINDER_TITLE_PREFIX = "[리마인드] ";

  /** alarms.title 컬럼 길이(VARCHAR 255). */
  static final int PUSH_TITLE_MAX_LENGTH = 255;

  /** 예약 발송을 받는 시각 [08:00, 21:00). 입력값(KST 벽시계 시각)의 시각만 보므로 서버 시간대와 무관하다. */
  private static final LocalTime SCHEDULE_WINDOW_START = LocalTime.of(8, 0);

  private static final LocalTime SCHEDULE_WINDOW_END = LocalTime.of(21, 0);

  private final OfficialNoticeRepositoryPort noticeRepositoryPort;
  private final OfficialNoticeImageService noticeImageService;
  private final AlarmRepositoryPort alarmRepositoryPort;
  private final AlarmTargetResolver alarmTargetResolver;
  private final AlarmInstantSenderPort alarmInstantSenderPort;
  private final AlarmScheduleSenderPort alarmScheduleSenderPort;
  private final AlarmScheduleDeleterPort alarmScheduleDeleterPort;
  private final AdminAccountRepositoryPort adminAccountRepositoryPort;
  private final OfficialNoticeReadCountPort readCountPort;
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
      AdminAccountRepositoryPort adminAccountRepositoryPort,
      OfficialNoticeReadCountPort readCountPort,
      Clock clock,
      @Value("${sopt.current.generation}") int currentGeneration) {
    this.noticeRepositoryPort = noticeRepositoryPort;
    this.noticeImageService = noticeImageService;
    this.alarmRepositoryPort = alarmRepositoryPort;
    this.alarmTargetResolver = alarmTargetResolver;
    this.alarmInstantSenderPort = alarmInstantSenderPort;
    this.alarmScheduleSenderPort = alarmScheduleSenderPort;
    this.alarmScheduleDeleterPort = alarmScheduleDeleterPort;
    this.adminAccountRepositoryPort = adminAccountRepositoryPort;
    this.readCountPort = readCountPort;
    this.clock = clock;
    this.currentGeneration = currentGeneration;
  }

  /**
   * 공지를 만들고 즉시 발송하거나 예약한다. 반환값은 공지 ID다.
   *
   * @param adminId 요청한 관리자 id. 작성자·수정자로 남긴다
   */
  @Transactional
  public long createNotice(CreateNoticeCommand command, Long adminId) {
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
    // 도메인 검증(링크·이미지 장수)을 S3를 부르는 이미지 검사보다 먼저 한다.
    OfficialNotice created =
        OfficialNotice.create(
            command.title(),
            command.content(),
            command.linkType(),
            command.link(),
            command.imageUrls(),
            adminId);
    noticeImageService.validate(command.imageUrls(), Set.of());
    OfficialNotice notice = noticeRepositoryPort.save(created);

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

  /**
   * status는 조회 시각 기준이다. 예약 시각이 지난 예약은 상태 콜백이 없어도 COMPLETED로 준다. 작성자·수정자는 작성자를 기록하기 전에 만든 공지나 지워진
   * 계정이면 null이다.
   */
  public NoticeDetailView getNotice(long noticeId) {
    OfficialNotice notice = findNotice(noticeId);
    // 발송 정보가 없으면(404) 리마인드·확인 집계를 읽지 않는다.
    Alarm alarm = findAlarm(noticeId);
    LocalDateTime now = LocalDateTime.now(clock);
    NoticeReminderSummary reminders =
        alarmRepositoryPort
            .findReminderSummaries(List.of(noticeId))
            .getOrDefault(noticeId, NoticeReminderSummary.NONE);
    Map<Long, Long> readCounts =
        countReaders(List.of(new OfficialNoticeWithAlarm(notice, alarm)), now);
    NoticeView view = NoticeView.of(notice, alarm, reminders, readCounts, now);
    Map<Long, NoticeAuthor> authors = findAuthors(notice.createdBy(), notice.updatedBy());
    return new NoticeDetailView(
        view, authorOf(authors, notice.createdBy()), authorOf(authors, notice.updatedBy()));
  }

  public NoticeListResult getNotices(Integer generation, AlarmStatus status, int page, int size) {
    LocalDateTime now = LocalDateTime.now(clock);
    List<OfficialNoticeWithAlarm> rows =
        noticeRepositoryPort.findAllWithAlarm(generation, status, now, page, size);
    // 리마인드 집계는 공지 ID들로 한 번에 읽는다.
    Map<Long, NoticeReminderSummary> reminders =
        alarmRepositoryPort.findReminderSummaries(
            rows.stream().map(row -> row.notice().id()).toList());
    Map<Long, Long> readCounts = countReaders(rows, now);
    List<NoticeView> notices =
        rows.stream()
            .map(
                row ->
                    NoticeView.of(
                        row.notice(),
                        row.alarm(),
                        reminders.getOrDefault(row.notice().id(), NoticeReminderSummary.NONE),
                        readCounts,
                        now))
            .toList();
    return new NoticeListResult(notices, noticeRepositoryPort.count(generation, status, now));
  }

  /** 확인 인원은 발송된 공지만 센다(발송 전·실패는 null로 주므로 읽지 않는다). 공지 ID들로 한 번에 읽는다. */
  private Map<Long, Long> countReaders(List<OfficialNoticeWithAlarm> rows, LocalDateTime now) {
    List<Long> sentNoticeIds =
        rows.stream().filter(row -> row.alarm().isSent(now)).map(row -> row.notice().id()).toList();
    return sentNoticeIds.isEmpty() ? Map.of() : readCountPort.countReaders(sentNoticeIds);
  }

  /**
   * 발송 전 대상 인원. 활동 회원(ACTIVE)만 센다. 작성 때와 같이 현재 기수·파트로 계산한다(part를 비우면 전체 파트). 전체 발송(ALL)은 push가 토픽으로
   * 보내 서버가 수신자 수를 정할 수 없으므로 null이다. CSV는 첨부한 목록의 크기라 서버가 셀 필요가 없다(400).
   */
  public Integer getTargetCount(AlarmTargetType targetType, AlarmTargetPart part) {
    return switch (targetType) {
      case ALL -> null;
      case ACTIVE -> {
        AlarmTarget target =
            AlarmTarget.partialForActive(
                currentGeneration, Objects.nonNull(part) ? part : AlarmTargetPart.ALL, null);
        yield alarmTargetResolver.resolveTargetIds(target, currentGeneration).size();
      }
      case CSV ->
          throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_TARGET_COUNT_TYPE);
    };
  }

  /**
   * 발송 대상은 바꿀 수 없다. 발송 전이면 본문·이미지·링크와 함께 푸시 문구와 발송 일시도 바꾸고 예약을 다시 잡는다. 발송 후면 본문·이미지·링크만 바꾼다.
   *
   * <p>내용과 일시가 모두 기존과 같으면 아무것도 쓰지 않는다. 쓰면 수정 시각·수정자가 바뀌어 "수정됨"으로 보인다.
   *
   * @param adminId 요청한 관리자 id. 내용을 바꾸면 수정자로 남긴다
   */
  @Transactional
  public void updateNotice(long noticeId, UpdateNoticeCommand command, Long adminId) {
    // 발송 정보를 먼저 잠근다. 같은 공지를 동시에 바꾸는 요청은 여기서 차례를 기다린다.
    Alarm alarm = findAlarmForUpdate(noticeId);
    OfficialNotice notice = findNotice(noticeId);
    LocalDateTime now = LocalDateTime.now(clock);
    rejectIfSendingSoon(alarm, now);
    boolean contentChanged =
        !notice.hasSameContent(
            command.title(),
            command.content(),
            command.linkType(),
            command.link(),
            command.imageUrls());

    if (!alarm.isWaitingToSend(now)) {
      // 발송 완료 공지의 수정 폼은 일시를 보내지 않는다. 일시가 왔다면 발송 전 폼을 띄운 사이 예약 시각이 지난 것이다.
      // 파싱 전에 필드가 있는지만 본다. 하나만 오거나 형식이 틀려도 같은 이유(이미 발송됨)로 거절한다.
      if (Objects.nonNull(command.postDate()) || Objects.nonNull(command.postTime())) {
        throw new OfficialNoticeException(OfficialNoticeFailure.NOTICE_ALREADY_SENT);
      }
      // 발송 후에는 공지 본문만 바꾼다. 이미 나간 푸시 문구(alarms)는 그대로 둔다.
      if (contentChanged) {
        OfficialNotice updated = applyUpdate(notice, command, adminId, now);
        noticeImageService.validate(command.imageUrls(), notice.imageUrls());
        noticeRepositoryPort.save(updated);
      }
      return;
    }

    // 수정 폼이 기존 일시를 그대로 보내도 변경으로 보지 않는다(기존 예약이 예약 가능 시간 밖이어도 그대로 둔다).
    Optional<LocalDateTime> requestedAt = parseSchedule(command.postDate(), command.postTime());
    boolean scheduleChanged = requestedAt.filter(at -> !at.equals(alarm.intendedAt())).isPresent();
    if (!contentChanged && !scheduleChanged) {
      return;
    }

    OfficialNotice updated = applyUpdate(notice, command, adminId, now);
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

  /**
   * 발송된 공지를 첫 발송과 같은 대상에게 즉시 다시 보낸다. 푸시 제목은 "[리마인드] " + 현재 공지 제목, 본문·링크는 현재 공지 내용이다. 예약 가능
   * 시간(08:00~20:59) 제한은 받지 않는다.
   *
   * <p>발송 기록은 alarms에 리마인드 행으로 쌓고, 공지 행은 건드리지 않는다(updatedAt이 바뀌면 "수정됨"으로 보인다).
   *
   * <p>첫 발송을 잠가 같은 공지의 수정·삭제와 차례로 처리한다. 같은 공지의 리마인드도 차례로 처리되지만 중복으로 보고 거절하지는 않는다. 새 4xx가 생기면 레거시와
   * 계약이 달라지므로, 중복 클릭은 어드민 화면이 막는다.
   *
   * <p>push 호출이 실패하면 리마인드 행은 롤백된다. 실제로는 나갔는데 실패로 보이는 경우(응답 지연, 앱 서버 웹훅 실패로 인한 500)에는 푸시만 남고 기록은 없다.
   * 클래스 설명의 외부 호출 정합성과 같은 한계다.
   */
  @Transactional
  public void sendReminder(long noticeId) {
    Alarm firstSend = findAlarmForUpdate(noticeId);
    OfficialNotice notice = findNotice(noticeId);
    LocalDateTime now = LocalDateTime.now(clock);
    // 발송 전 예약과 실패한 발송은 받은 사람이 없다.
    if (!firstSend.isSent(now)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.NOTICE_NOT_SENT);
    }
    // 공지 즉시 발송과 같이 저장을 먼저 한다. push 호출이 실패하면 리마인드 행도 롤백된다.
    Alarm reminder =
        alarmRepositoryPort.save(
            Alarm.noticeReminder(
                firstSend, toPushContent(notice, reminderTitle(notice.title())), now));
    alarmInstantSenderPort.send(reminder);
    alarmRepositoryPort.save(reminder.complete(LocalDateTime.now(clock)));
  }

  private static OfficialNotice applyUpdate(
      OfficialNotice notice, UpdateNoticeCommand command, Long adminId, LocalDateTime now) {
    return notice.update(
        command.title(),
        command.content(),
        command.linkType(),
        command.link(),
        command.imageUrls(),
        adminId,
        now);
  }

  /** 작성자·수정자 이름을 한 번에 읽는다. 지워진 계정은 결과에 없다. */
  private Map<Long, NoticeAuthor> findAuthors(Long... adminIds) {
    List<Long> ids = Stream.of(adminIds).filter(Objects::nonNull).distinct().toList();
    if (ids.isEmpty()) {
      return Map.of();
    }
    return adminAccountRepositoryPort.findAllByIds(ids).stream()
        .map(NoticeAuthor::from)
        .collect(Collectors.toMap(NoticeAuthor::id, Function.identity()));
  }

  private static NoticeAuthor authorOf(Map<Long, NoticeAuthor> authors, Long adminId) {
    return Objects.isNull(adminId) ? null : authors.get(adminId);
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
        .findFirstSendByNoticeIdForUpdate(noticeId)
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
  }

  private Alarm findAlarm(long noticeId) {
    return alarmRepositoryPort
        .findFirstSendByNoticeId(noticeId)
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
  }

  /** 푸시 문구는 공지 제목과 본문 앞부분으로 채운다. 카테고리는 공식 공지(OFFICIAL_NOTICE)다. */
  private static AlarmContent toPushContent(OfficialNotice notice) {
    return toPushContent(notice, notice.title());
  }

  private static AlarmContent toPushContent(OfficialNotice notice, String pushTitle) {
    String pushBody = abbreviateForPush(notice.content());
    return switch (notice.linkType()) {
      case WEB ->
          AlarmContent.withWebLink(
              pushTitle, pushBody, AlarmCategory.OFFICIAL_NOTICE, notice.linkPath());
      case APP ->
          AlarmContent.withAppLink(
              pushTitle, pushBody, AlarmCategory.OFFICIAL_NOTICE, notice.linkPath());
      case NONE -> AlarmContent.withoutLink(pushTitle, pushBody, AlarmCategory.OFFICIAL_NOTICE);
    };
  }

  /**
   * "[리마인드] " + 제목. alarms.title(VARCHAR 255)을 넘지 않게 코드포인트 단위로 자른다. 20자 제한 전에 만든 긴 제목의 공지만 해당한다.
   */
  static String reminderTitle(String title) {
    String reminderTitle = REMINDER_TITLE_PREFIX + title;
    if (reminderTitle.codePointCount(0, reminderTitle.length()) <= PUSH_TITLE_MAX_LENGTH) {
      return reminderTitle;
    }
    return reminderTitle.substring(0, reminderTitle.offsetByCodePoints(0, PUSH_TITLE_MAX_LENGTH));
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
   *
   * <p>시각은 08:00부터 20:59까지만 받는다(어드민 디자인의 예약 불가 시간). 작성(예약)과 일시를 바꾼 수정에만 적용한다.
   */
  private static LocalDateTime requireSchedulable(LocalDateTime intendedAt, LocalDateTime now) {
    if (!intendedAt.isAfter(now.plusMinutes(LOCKED_MINUTES_BEFORE_SEND))) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME);
    }
    LocalTime time = intendedAt.toLocalTime();
    if (time.isBefore(SCHEDULE_WINDOW_START) || !time.isBefore(SCHEDULE_WINDOW_END)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME_WINDOW);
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
          // 같은 id가 여러 번 와도 push는 한 번만 보낸다. 대상 인원(targetCount)이 부풀지 않게 저장할 때 거른다.
        case CSV -> AlarmTarget.partialForCsv(generation, targetList.stream().distinct().toList());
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
   * @param targetCount 발송 대상 인원(저장한 대상 수). 전체 발송(ALL)은 push가 토픽으로 앱 사용자 전원에게 보내 서버가 수신자 수를 정할 수 없어
   *     null
   * @param editedAfterSend 첫 발송이 나간 뒤 공지 내용을 수정했는지(updatedAt > intendedAt). 즉시 발송도 intendedAt이 발송
   *     시각이다. 리마인드는 공지 행을 바꾸지 않으므로 수정으로 보지 않는다
   * @param reminders 리마인드 횟수와 마지막 리마인드 시각
   * @param readCount 확인 인원. 첫 발송이나 리마인드의 알림함 행을 하나라도 읽은 사용자 수. 발송 전이거나 실패한 공지는 null. 전체 발송(ALL)도 센다
   *     (분모 targetCount만 null)
   */
  public record NoticeView(
      OfficialNotice notice,
      Alarm alarm,
      AlarmStatus status,
      Integer targetCount,
      boolean editedAfterSend,
      NoticeReminderSummary reminders,
      Long readCount) {

    /**
     * @param alarm 공지의 첫 발송
     * @param readCounts 공지 ID별 확인 인원. 발송된 공지가 여기 없으면 0명이다
     */
    static NoticeView of(
        OfficialNotice notice,
        Alarm alarm,
        NoticeReminderSummary reminders,
        Map<Long, Long> readCounts,
        LocalDateTime now) {
      return new NoticeView(
          notice,
          alarm,
          alarm.statusAt(now),
          targetCountOf(alarm.target()),
          isEditedAfterSend(notice, alarm, now),
          reminders,
          alarm.isSent(now) ? readCounts.getOrDefault(notice.id(), 0L) : null);
    }

    private static Integer targetCountOf(AlarmTarget target) {
      if (AlarmTargetType.ALL.equals(target.targetType()) || Objects.isNull(target.targetIds())) {
        return null;
      }
      return target.targetIds().size();
    }

    private static boolean isEditedAfterSend(
        OfficialNotice notice, Alarm alarm, LocalDateTime now) {
      return alarm.isSent(now)
          && Objects.nonNull(notice.updatedAt())
          && notice.updatedAt().isAfter(alarm.intendedAt());
    }
  }

  /**
   * @param createdBy 작성한 관리자. 작성자를 기록하기 전에 만든 공지나 지워진 계정이면 null
   * @param updatedBy 마지막으로 수정한 관리자(발송 전 공지의 일시만 바꾼 경우 포함). 작성 때는 작성자와 같다
   */
  public record NoticeDetailView(NoticeView view, NoticeAuthor createdBy, NoticeAuthor updatedBy) {}

  public record NoticeAuthor(long id, String name) {

    static NoticeAuthor from(AdminAccount account) {
      return new NoticeAuthor(account.id(), account.name());
    }
  }

  public record NoticeListResult(List<NoticeView> notices, int totalCount) {}
}
