package org.sopt.makers.domain.admin.officialnotice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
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
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmTargetResolver;
import org.sopt.makers.domain.admin.auth.AdminAccount;
import org.sopt.makers.domain.admin.auth.AdminAccountType;
import org.sopt.makers.domain.admin.auth.port.AdminAccountRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.OfficialNoticeWithAlarm;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeReadCountPort;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.CreateNoticeCommand;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.UpdateNoticeCommand;

class OfficialNoticeServiceTest {

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final int CURRENT_GENERATION = 37;
  private static final long NOTICE_ID = 7L;
  private static final long ALARM_ID = 20L;
  private static final long ADMIN_ID = 21L;

  private final OfficialNoticeRepositoryPort noticePort = mock(OfficialNoticeRepositoryPort.class);
  private final OfficialNoticeImageService imageService = mock(OfficialNoticeImageService.class);
  private final AlarmRepositoryPort alarmPort = mock(AlarmRepositoryPort.class);
  private final AlarmTargetResolver targetResolver = mock(AlarmTargetResolver.class);
  private final AlarmInstantSenderPort instantSender = mock(AlarmInstantSenderPort.class);
  private final AlarmScheduleSenderPort scheduleSender = mock(AlarmScheduleSenderPort.class);
  private final AlarmScheduleDeleterPort scheduleDeleter = mock(AlarmScheduleDeleterPort.class);
  private final AdminAccountRepositoryPort adminPort = mock(AdminAccountRepositoryPort.class);
  private final OfficialNoticeReadCountPort readCountPort = mock(OfficialNoticeReadCountPort.class);
  private final OfficialNoticeService service =
      new OfficialNoticeService(
          noticePort,
          imageService,
          alarmPort,
          targetResolver,
          instantSender,
          scheduleSender,
          scheduleDeleter,
          adminPort,
          readCountPort,
          Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE),
          CURRENT_GENERATION);

  private final AtomicLong alarmIds = new AtomicLong(ALARM_ID);

  @BeforeEach
  void setUp() {
    when(noticePort.save(any()))
        .thenAnswer(
            inv -> {
              OfficialNotice n = inv.getArgument(0);
              return n.id() != null
                  ? n
                  : new OfficialNotice(
                      NOTICE_ID,
                      n.title(),
                      n.content(),
                      n.linkType(),
                      n.linkPath(),
                      n.imageUrls(),
                      null,
                      NOW,
                      NOW,
                      null,
                      null);
            });
    when(alarmPort.save(any()))
        .thenAnswer(
            inv -> {
              Alarm a = inv.getArgument(0);
              return a.id() != null
                  ? a
                  : new Alarm(
                      alarmIds.getAndIncrement(),
                      a.status(),
                      a.type(),
                      a.target(),
                      a.content(),
                      a.intendedAt(),
                      a.sendAt(),
                      NOW,
                      a.noticeId(),
                      a.isReminder());
            });
    when(targetResolver.resolveTargetIds(any(), anyInt())).thenReturn(List.of("1", "2"));
  }

  @Test
  @DisplayName("즉시 발송은 공지와 발송 정보를 저장한 뒤 noticeId를 실어 보내고 완료로 기록한다")
  void createInstant() {
    long id =
        service.createNotice(
            create(AlarmType.INSTANT, AlarmTargetType.ACTIVE, null, null), ADMIN_ID);

    assertThat(id).isEqualTo(NOTICE_ID);
    ArgumentCaptor<Alarm> sent = ArgumentCaptor.forClass(Alarm.class);
    InOrder order = inOrder(noticePort, alarmPort, instantSender);
    order.verify(noticePort).save(any());
    order.verify(alarmPort).save(any());
    order.verify(instantSender).send(sent.capture());
    order.verify(alarmPort).save(any());
    assertThat(sent.getValue().noticeId()).isEqualTo(NOTICE_ID);
    assertThat(sent.getValue().content().category()).isEqualTo(AlarmCategory.OFFICIAL_NOTICE);
    assertThat(sent.getValue().target().targetIds()).containsExactly("1", "2");
    assertThat(sent.getValue().target().generation()).isEqualTo(CURRENT_GENERATION);
    verify(targetResolver).resolveTargetIds(any(), eq(CURRENT_GENERATION));
  }

  @Test
  @DisplayName("예약 발송은 저장 뒤 EventBridge 예약을 만든다")
  void createReserved() {
    service.createNotice(
        create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-01", "12:30"), ADMIN_ID);

    ArgumentCaptor<Alarm> scheduled = ArgumentCaptor.forClass(Alarm.class);
    verify(scheduleSender).send(scheduled.capture());
    assertThat(scheduled.getValue().id()).isEqualTo(ALARM_ID);
    assertThat(scheduled.getValue().noticeId()).isEqualTo(NOTICE_ID);
    assertThat(scheduled.getValue().intendedAt()).isEqualTo(NOW.withHour(12).withMinute(30));
    verifyNoInteractions(instantSender);
  }

  @Test
  @DisplayName("푸시 본문은 공지 본문 앞 100자로 자른다(넘으면 97자 + ...). 이모지를 반으로 자르지 않는다")
  void abbreviatesPushContent() {
    String emoji = "😀";
    String longContent = emoji.repeat(120);

    String pushBody = OfficialNoticeService.abbreviateForPush(longContent);

    assertThat(pushBody.codePointCount(0, pushBody.length())).isEqualTo(100);
    assertThat(pushBody).isEqualTo(emoji.repeat(97) + "...");
    assertThat(OfficialNoticeService.abbreviateForPush("짧은 글")).isEqualTo("짧은 글");
  }

  @Test
  @DisplayName("예약 시각이 1분 뒤보다 가깝거나, 없는 날짜거나, 일시가 하나만 오면 거절한다")
  void rejectsInvalidSchedule() {
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-01", "10:01"), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME);
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-02-30", "10:00"), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_FORMAT);
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", null), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SEND_TYPE);
    // 일시 검증은 S3를 부르는 이미지 검사보다 먼저다
    verifyNoInteractions(noticePort, scheduleSender, imageService);
  }

  @Test
  @DisplayName("CSV 대상이 비었거나 전체 발송에 파트를 지정하면 거절한다")
  void rejectsInvalidTarget() {
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.INSTANT, AlarmTargetType.CSV, null, null), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_TARGET);
    CreateNoticeCommand partForAll =
        new CreateNoticeCommand(
            AlarmType.INSTANT,
            "제목",
            "본문",
            AlarmTargetType.ALL,
            AlarmTargetPart.SERVER,
            null,
            null,
            AlarmLinkType.NONE,
            null,
            List.of(),
            null,
            null);
    assertFailure(
        () -> service.createNotice(partForAll, ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_TARGET);
  }

  @Test
  @DisplayName("발송 전 공지를 수정하면 푸시 문구와 시각을 바꾸고 예약을 다시 잡는다")
  void updateBeforeSend() {
    LocalDateTime previous = NOW.plusHours(1);
    givenNoticeAndAlarm(reserved(previous));

    service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "12:00"), ADMIN_ID);

    ArgumentCaptor<Alarm> rescheduled = ArgumentCaptor.forClass(Alarm.class);
    verify(scheduleSender).reschedule(rescheduled.capture(), eq(previous));
    assertThat(rescheduled.getValue().content().title()).isEqualTo("새 제목");
    assertThat(rescheduled.getValue().intendedAt()).isEqualTo(NOW.withHour(12));
  }

  @Test
  @DisplayName("발송 후 공지를 수정하면 공지 본문만 바꾸고 푸시 문구와 예약은 그대로 둔다")
  void updateAfterSend() {
    Alarm sent = reserved(NOW.minusMinutes(5));
    givenNoticeAndAlarm(sent);

    service.updateNotice(NOTICE_ID, update("새 제목", null, null), ADMIN_ID);

    ArgumentCaptor<OfficialNotice> saved = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort).save(saved.capture());
    assertThat(saved.getValue().title()).isEqualTo("새 제목");
    assertThat(saved.getValue().updatedAt()).isEqualTo(NOW);
    assertThat(saved.getValue().updatedBy()).isEqualTo(ADMIN_ID);
    verify(alarmPort, never()).save(any());
    verifyNoInteractions(scheduleSender);
  }

  @Test
  @DisplayName("발송된 공지에 일시가 오면 값과 관계없이(기존 값, 하나만, 형식 오류) NOTICE_ALREADY_SENT로 거절한다")
  void rejectsScheduleAfterSend() {
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(5)));

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-02", "10:00"), ADMIN_ID),
        OfficialNoticeFailure.NOTICE_ALREADY_SENT);
    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "09:55"), ADMIN_ID),
        OfficialNoticeFailure.NOTICE_ALREADY_SENT);
    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", null, "10:00"), ADMIN_ID),
        OfficialNoticeFailure.NOTICE_ALREADY_SENT);
    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", "2030-02-30", "10:00"), ADMIN_ID),
        OfficialNoticeFailure.NOTICE_ALREADY_SENT);
    verify(noticePort, never()).save(any());
  }

  @Test
  @DisplayName("제목은 코드포인트 20자까지 받는다(이모지 20자는 통과, 21자는 거절)")
  void limitsTitleLength() {
    service.createNotice(createWithTitle("가".repeat(20)), ADMIN_ID);
    service.createNotice(createWithTitle("😀".repeat(20)), ADMIN_ID);

    assertFailure(
        () -> service.createNotice(createWithTitle("가".repeat(21)), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_TITLE_LENGTH);
    assertFailure(
        () -> service.createNotice(createWithTitle("😀".repeat(21)), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_TITLE_LENGTH);
  }

  @Test
  @DisplayName("수정은 제목이 바뀐 경우에만 20자를 본다. 제한 전에 만든 긴 제목도 본문은 고칠 수 있다")
  void checksTitleLengthOnlyWhenChanged() {
    String longTitle = "가".repeat(30);
    givenNoticeAndAlarm(notice(longTitle, null, null), reserved(NOW.minusMinutes(5)));

    service.updateNotice(
        NOTICE_ID,
        new UpdateNoticeCommand(
            longTitle, "새 본문", AlarmLinkType.NONE, null, List.of("old.png"), null, null),
        ADMIN_ID);
    verify(noticePort).save(any());

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("나".repeat(21), null, null), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_TITLE_LENGTH);
  }

  @Test
  @DisplayName("예약 시각은 [08:00, 21:00)만 받는다")
  void limitsScheduleWindowOnCreate() {
    service.createNotice(
        create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", "08:00"), ADMIN_ID);
    service.createNotice(
        create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", "20:59"), ADMIN_ID);

    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", "07:59"), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME_WINDOW);
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", "21:00"), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME_WINDOW);
    // 즉시 발송은 시각 제한이 없다
    service.createNotice(create(AlarmType.INSTANT, AlarmTargetType.ALL, null, null), ADMIN_ID);
  }

  @Test
  @DisplayName("수정은 일시를 바꿀 때만 예약 가능 시간을 본다. 기존 일시를 그대로 보내면 시간 밖이어도 둔다")
  void limitsScheduleWindowOnlyWhenChanged() {
    LocalDateTime outsideWindow = LocalDateTime.of(2030, 1, 1, 22, 0);
    givenNoticeAndAlarm(reserved(outsideWindow));

    service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "22:00"), ADMIN_ID);
    verify(scheduleSender).reschedule(any(), eq(outsideWindow));

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "21:00"), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME_WINDOW);
  }

  @Test
  @DisplayName("작성은 작성자·수정자를, 수정은 수정자만 요청한 관리자로 남긴다")
  void recordsAuthors() {
    service.createNotice(create(AlarmType.INSTANT, AlarmTargetType.ALL, null, null), ADMIN_ID);
    ArgumentCaptor<OfficialNotice> created = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort).save(created.capture());
    assertThat(created.getValue().createdBy()).isEqualTo(ADMIN_ID);
    assertThat(created.getValue().updatedBy()).isEqualTo(ADMIN_ID);

    givenNoticeAndAlarm(notice("제목", 1L, 1L), reserved(NOW.plusHours(1)));
    service.updateNotice(NOTICE_ID, update("새 제목", null, null), ADMIN_ID);
    ArgumentCaptor<OfficialNotice> updated = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort, times(2)).save(updated.capture());
    assertThat(updated.getValue().createdBy()).isEqualTo(1L);
    assertThat(updated.getValue().updatedBy()).isEqualTo(ADMIN_ID);
  }

  @Test
  @DisplayName("내용과 일시가 모두 같으면 아무것도 쓰지 않는다(발송 전·후 모두). 링크 NONE의 주소와 이미지 null은 저장 기준으로 비교한다")
  void skipsUnchangedUpdate() {
    givenNoticeAndAlarm(notice("제목", null, null, List.of()), reserved(NOW.plusHours(1)));
    service.updateNotice(
        NOTICE_ID,
        new UpdateNoticeCommand(
            "제목", "본문", AlarmLinkType.NONE, "무시되는 주소", null, "2030-01-01", "11:00"),
        ADMIN_ID);

    givenNoticeAndAlarm(notice("제목", null, null, List.of()), reserved(NOW.minusMinutes(5)));
    service.updateNotice(
        NOTICE_ID,
        new UpdateNoticeCommand("제목", "본문", AlarmLinkType.NONE, null, List.of(), null, null),
        ADMIN_ID);

    verify(noticePort, never()).save(any());
    verify(alarmPort, never()).save(any());
    verifyNoInteractions(scheduleSender, imageService);
  }

  @Test
  @DisplayName("발송 전 공지의 일시만 바꿔도 수정 시각·수정자를 남기고 예약을 다시 잡는다")
  void updatesScheduleOnly() {
    givenNoticeAndAlarm(notice("제목", null, null, List.of()), reserved(NOW.plusHours(1)));

    service.updateNotice(
        NOTICE_ID,
        new UpdateNoticeCommand(
            "제목", "본문", AlarmLinkType.NONE, null, List.of(), "2030-01-01", "12:00"),
        ADMIN_ID);

    ArgumentCaptor<OfficialNotice> saved = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort).save(saved.capture());
    assertThat(saved.getValue().updatedBy()).isEqualTo(ADMIN_ID);
    assertThat(saved.getValue().updatedAt()).isEqualTo(NOW);
    verify(scheduleSender).reschedule(any(), any());
  }

  @Test
  @DisplayName("CSV 대상은 중복 id를 거른 뒤 저장해 대상 인원이 부풀지 않는다")
  void deduplicatesCsvTargets() {
    service.createNotice(
        new CreateNoticeCommand(
            AlarmType.INSTANT,
            "제목",
            "본문",
            AlarmTargetType.CSV,
            null,
            null,
            List.of("1", "2", "1"),
            AlarmLinkType.NONE,
            null,
            List.of(),
            null,
            null),
        ADMIN_ID);

    ArgumentCaptor<AlarmTarget> target = ArgumentCaptor.forClass(AlarmTarget.class);
    verify(targetResolver).resolveTargetIds(target.capture(), anyInt());
    assertThat(target.getValue().targetIds()).containsExactly("1", "2");
  }

  @Test
  @DisplayName("대상 인원: 활동 회원은 현재 기수로 세고(파트를 비우면 전체), 전체 발송은 null, CSV는 거절한다")
  void countsTargets() {
    assertThat(service.getTargetCount(AlarmTargetType.ACTIVE, null)).isEqualTo(2);
    ArgumentCaptor<AlarmTarget> target = ArgumentCaptor.forClass(AlarmTarget.class);
    verify(targetResolver).resolveTargetIds(target.capture(), eq(CURRENT_GENERATION));
    assertThat(target.getValue().targetPart()).isEqualTo(AlarmTargetPart.ALL);
    assertThat(target.getValue().generation()).isEqualTo(CURRENT_GENERATION);

    assertThat(service.getTargetCount(AlarmTargetType.ALL, AlarmTargetPart.SERVER)).isNull();
    assertFailure(
        () -> service.getTargetCount(AlarmTargetType.CSV, null),
        OfficialNoticeFailure.INVALID_NOTICE_TARGET_COUNT_TYPE);
  }

  @Test
  @DisplayName("상세는 작성자·수정자 이름을 한 번에 읽고, 지워진 계정은 null이다")
  void getsAuthors() {
    givenNoticeAndAlarm(notice("제목", 1L, 2L), reserved(NOW.minusMinutes(5)));
    when(adminPort.findAllByIds(any()))
        .thenReturn(
            List.of(new AdminAccount(1L, "a@sopt.org", "pw", "메이커스", AdminAccountType.MAKERS)));

    OfficialNoticeService.NoticeDetailView detail = service.getNotice(NOTICE_ID);

    assertThat(detail.createdBy()).isEqualTo(new OfficialNoticeService.NoticeAuthor(1L, "메이커스"));
    assertThat(detail.updatedBy()).isNull();
    verify(adminPort).findAllByIds(List.of(1L, 2L));
  }

  @Test
  @DisplayName("이관한 공지(작성자 null)는 계정을 조회하지 않는다")
  void skipsAuthorLookupWithoutAuthors() {
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(5)));

    OfficialNoticeService.NoticeDetailView detail = service.getNotice(NOTICE_ID);

    assertThat(detail.createdBy()).isNull();
    verifyNoInteractions(adminPort);
  }

  @Test
  @DisplayName("대상 인원은 저장한 대상 수이고 전체 발송은 null이다. 발송 뒤 수정했으면 editedAfterSend다")
  void viewsTargetCountAndEditedAfterSend() {
    Alarm csv =
        new Alarm(
            ALARM_ID,
            AlarmStatus.COMPLETED,
            AlarmType.INSTANT,
            AlarmTarget.partialForCsv(CURRENT_GENERATION, List.of("1", "2", "3")),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
            NOW.minusHours(2),
            NOW.minusHours(2),
            NOW.minusHours(2),
            NOTICE_ID);
    OfficialNotice editedLater =
        new OfficialNotice(
            NOTICE_ID,
            "제목",
            "본문",
            AlarmLinkType.NONE,
            null,
            List.of(),
            null,
            NOW.minusHours(3),
            NOW.minusHours(1),
            null,
            null);
    OfficialNotice notEdited =
        new OfficialNotice(
            NOTICE_ID,
            "제목",
            "본문",
            AlarmLinkType.NONE,
            null,
            List.of(),
            null,
            NOW.minusHours(3),
            NOW.minusHours(3),
            null,
            null);

    OfficialNoticeService.NoticeView edited =
        OfficialNoticeService.NoticeView.of(
            editedLater, csv, NoticeReminderSummary.NONE, Map.of(), NOW);
    assertThat(edited.targetCount()).isEqualTo(3);
    assertThat(edited.editedAfterSend()).isTrue();
    assertThat(
            OfficialNoticeService.NoticeView.of(
                    notEdited, csv, NoticeReminderSummary.NONE, Map.of(), NOW)
                .editedAfterSend())
        .isFalse();

    // 예약 시각 전이면 수정해도 발송 뒤 수정이 아니다. 전체 발송의 대상 인원은 null이다
    OfficialNoticeService.NoticeView waiting =
        OfficialNoticeService.NoticeView.of(
            editedLater, reserved(NOW.plusHours(1)), NoticeReminderSummary.NONE, Map.of(), NOW);
    assertThat(waiting.editedAfterSend()).isFalse();
    assertThat(waiting.targetCount()).isNull();
  }

  @Test
  @DisplayName("발송 1분 전부터는 수정과 삭제를 막는다")
  void locksBeforeSend() {
    givenNoticeAndAlarm(reserved(NOW.plusSeconds(30)));

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", null, null), ADMIN_ID),
        OfficialNoticeFailure.NOTICE_SENDING_SOON);
    assertFailure(() -> service.deleteNotice(NOTICE_ID), OfficialNoticeFailure.NOTICE_SENDING_SOON);
    // 잠금을 쥔 채로 S3를 부르지 않는다
    verifyNoInteractions(imageService);
  }

  @Test
  @DisplayName("발송 전 공지를 지우면 발송 정보와 예약도 지운다")
  void deleteBeforeSend() {
    Alarm alarm = reserved(NOW.plusHours(1));
    givenNoticeAndAlarm(alarm);

    service.deleteNotice(NOTICE_ID);

    ArgumentCaptor<OfficialNotice> saved = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort).save(saved.capture());
    assertThat(saved.getValue().deletedAt()).isEqualTo(NOW);
    verify(alarmPort).delete(alarm);
    verify(scheduleDeleter).delete(ALARM_ID, alarm.intendedAt());
  }

  @Test
  @DisplayName("발송 후 공지를 지우면 발송 정보는 이력으로 남긴다")
  void deleteAfterSend() {
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(5)));

    service.deleteNotice(NOTICE_ID);

    verify(noticePort).save(any());
    verify(alarmPort, never()).delete(any());
    verifyNoInteractions(scheduleDeleter);
  }

  @Test
  @DisplayName("상세의 상태는 조회 시각 기준이다")
  void getNoticeStatusAtNow() {
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(5)));

    assertThat(service.getNotice(NOTICE_ID).view().status()).isEqualTo(AlarmStatus.COMPLETED);
  }

  @Test
  @DisplayName("이미 붙어 있던 이미지는 수정 검사에서 기존 이미지로 넘긴다")
  void passesAttachedImagesToValidation() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));

    service.updateNotice(NOTICE_ID, update("새 제목", null, null), ADMIN_ID);

    verify(imageService).validate(List.of("new.png"), List.of("old.png"));
  }

  @Test
  @DisplayName("리마인드는 첫 발송의 대상에게 [리마인드] 제목과 현재 본문·링크로 즉시 보내고, 공지 행은 건드리지 않는다")
  void sendsReminder() {
    Alarm firstSend =
        new Alarm(
            ALARM_ID,
            AlarmStatus.COMPLETED,
            AlarmType.RESERVED,
            AlarmTarget.partialForCsv(CURRENT_GENERATION, List.of("1", "2", "3")),
            AlarmContent.withoutLink("옛 제목", "옛 본문", AlarmCategory.OFFICIAL_NOTICE),
            NOW.minusDays(1),
            NOW.minusDays(1),
            NOW.minusDays(2),
            NOTICE_ID);
    OfficialNotice notice =
        new OfficialNotice(
            NOTICE_ID,
            "현재 제목",
            "현재 본문",
            AlarmLinkType.WEB,
            "https://sopt.org",
            List.of(),
            null,
            NOW.minusDays(2),
            NOW.minusHours(1),
            null,
            null);
    givenNoticeAndAlarm(notice, firstSend);

    service.sendReminder(NOTICE_ID);

    ArgumentCaptor<Alarm> sent = ArgumentCaptor.forClass(Alarm.class);
    ArgumentCaptor<Alarm> saved = ArgumentCaptor.forClass(Alarm.class);
    InOrder order = inOrder(alarmPort, noticePort, instantSender);
    order.verify(alarmPort).findFirstSendByNoticeIdForUpdate(NOTICE_ID);
    order.verify(noticePort).findActiveById(NOTICE_ID);
    order.verify(alarmPort).save(any());
    order.verify(instantSender).send(sent.capture());
    order.verify(alarmPort).save(saved.capture());
    Alarm reminder = sent.getValue();
    assertThat(reminder.isReminder()).isTrue();
    assertThat(reminder.noticeId()).isEqualTo(NOTICE_ID);
    assertThat(reminder.type()).isEqualTo(AlarmType.INSTANT);
    assertThat(reminder.intendedAt()).isEqualTo(NOW);
    assertThat(reminder.target()).isEqualTo(firstSend.target());
    assertThat(reminder.content().title()).isEqualTo("[리마인드] 현재 제목");
    assertThat(reminder.content().content()).isEqualTo("현재 본문");
    assertThat(reminder.content().linkType()).isEqualTo(AlarmLinkType.WEB);
    assertThat(reminder.content().linkPath()).isEqualTo("https://sopt.org");
    assertThat(reminder.content().category()).isEqualTo(AlarmCategory.OFFICIAL_NOTICE);
    assertThat(saved.getValue().id()).isEqualTo(reminder.id());
    assertThat(saved.getValue().isReminder()).isTrue();
    assertThat(saved.getValue().sendAt()).isEqualTo(NOW);
    // 대상은 다시 계산하지 않고, 첫 발송과 공지 행은 그대로 둔다
    verifyNoInteractions(targetResolver);
    verify(noticePort, never()).save(any());
    verify(alarmPort, times(2)).save(any());
  }

  @Test
  @DisplayName("발송 전 예약이나 실패한 발송은 리마인드하지 않는다(예약 시각이 지나면 상태 콜백 없이도 보낸다)")
  void rejectsReminderBeforeSend() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));
    assertFailure(() -> service.sendReminder(NOTICE_ID), OfficialNoticeFailure.NOTICE_NOT_SENT);

    Alarm failed =
        new Alarm(
            ALARM_ID,
            AlarmStatus.FAILED,
            AlarmType.RESERVED,
            AlarmTarget.all(CURRENT_GENERATION),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
            NOW.minusHours(1),
            null,
            NOW.minusDays(1),
            NOTICE_ID);
    givenNoticeAndAlarm(failed);
    assertFailure(() -> service.sendReminder(NOTICE_ID), OfficialNoticeFailure.NOTICE_NOT_SENT);
    verifyNoInteractions(instantSender);
    verify(alarmPort, never()).save(any());

    // 예약 시각이 지난 예약은 성공 콜백 전(SCHEDULED)이어도 발송된 것으로 본다. 예약 가능 시간 제한도 받지 않는다
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(1)));
    service.sendReminder(NOTICE_ID);
    verify(instantSender).send(any());
  }

  @Test
  @DisplayName("push 호출이 실패하면 예외를 그대로 올리고 완료로 기록하지 않는다(리마인드 행은 트랜잭션과 함께 롤백된다)")
  void propagatesReminderSendFailure() {
    givenNoticeAndAlarm(reserved(NOW.minusHours(1)));
    doThrow(new AlarmException(AlarmFailure.FAIL_SEND_ALARM)).when(instantSender).send(any());

    assertThatThrownBy(() -> service.sendReminder(NOTICE_ID)).isInstanceOf(AlarmException.class);
    verify(alarmPort, times(1)).save(any());
  }

  @Test
  @DisplayName("지워진 공지는 리마인드하지 않는다(404)")
  void rejectsReminderForDeletedNotice() {
    when(alarmPort.findFirstSendByNoticeIdForUpdate(NOTICE_ID))
        .thenReturn(Optional.of(reserved(NOW.minusHours(1))));
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.empty());

    assertFailure(() -> service.sendReminder(NOTICE_ID), OfficialNoticeFailure.NOT_FOUND_NOTICE);
    verifyNoInteractions(instantSender);
  }

  @Test
  @DisplayName("리마인드 제목은 alarms.title 길이(255)에서 코드포인트 단위로 자른다")
  void truncatesReminderTitle() {
    assertThat(OfficialNoticeService.reminderTitle("공지")).isEqualTo("[리마인드] 공지");

    String longTitle = "😀".repeat(300);
    String title = OfficialNoticeService.reminderTitle(longTitle);
    assertThat(title.codePointCount(0, title.length()))
        .isEqualTo(OfficialNoticeService.PUSH_TITLE_MAX_LENGTH);
    assertThat(title).startsWith("[리마인드] 😀").endsWith("😀");
  }

  @Test
  @DisplayName("목록·상세의 리마인드 집계는 공지 ID들로 한 번에 읽고, 없으면 0회·null이다")
  void viewsReminderSummaries() {
    OfficialNotice reminded = notice("제목", null, null);
    OfficialNotice other =
        new OfficialNotice(
            NOTICE_ID + 1,
            "다른 공지",
            "본문",
            AlarmLinkType.NONE,
            null,
            List.of(),
            null,
            NOW.minusDays(1),
            NOW.minusDays(1),
            null,
            null);
    Alarm alarm = reserved(NOW.minusHours(1));
    when(noticePort.findAllWithAlarm(null, null, NOW, 0, 20))
        .thenReturn(
            List.of(
                new OfficialNoticeWithAlarm(reminded, alarm),
                new OfficialNoticeWithAlarm(other, alarm)));
    NoticeReminderSummary summary = new NoticeReminderSummary(2, NOW.minusMinutes(5));
    when(alarmPort.findReminderSummaries(List.of(NOTICE_ID, NOTICE_ID + 1)))
        .thenReturn(Map.of(NOTICE_ID, summary));

    List<OfficialNoticeService.NoticeView> views = service.getNotices(null, null, 0, 20).notices();

    assertThat(views.get(0).reminders()).isEqualTo(summary);
    assertThat(views.get(1).reminders()).isEqualTo(NoticeReminderSummary.NONE);
    verify(alarmPort).findReminderSummaries(any());

    givenNoticeAndAlarm(alarm);
    when(alarmPort.findReminderSummaries(List.of(NOTICE_ID)))
        .thenReturn(Map.of(NOTICE_ID, summary));
    assertThat(service.getNotice(NOTICE_ID).view().reminders()).isEqualTo(summary);
  }

  @Test
  @DisplayName("확인 인원은 발송된 공지만 한 번에 집계하고, 읽은 사람이 없으면 0, 발송 전·실패는 null이다")
  void viewsReadCounts() {
    Alarm sent = reserved(NOW.minusHours(1));
    Alarm waiting = reserved(NOW.plusHours(1));
    Alarm failed = reserved(NOW.minusHours(1)).fail();
    when(noticePort.findAllWithAlarm(null, null, NOW, 0, 20))
        .thenReturn(
            List.of(
                new OfficialNoticeWithAlarm(noticeWithId(NOTICE_ID), sent),
                new OfficialNoticeWithAlarm(noticeWithId(NOTICE_ID + 1), sent),
                new OfficialNoticeWithAlarm(noticeWithId(NOTICE_ID + 2), waiting),
                new OfficialNoticeWithAlarm(noticeWithId(NOTICE_ID + 3), failed)));
    when(readCountPort.countReaders(List.of(NOTICE_ID, NOTICE_ID + 1)))
        .thenReturn(Map.of(NOTICE_ID, 3L));

    List<OfficialNoticeService.NoticeView> views = service.getNotices(null, null, 0, 20).notices();

    assertThat(views)
        .extracting(OfficialNoticeService.NoticeView::readCount)
        .containsExactly(3L, 0L, null, null);
    verify(readCountPort).countReaders(List.of(NOTICE_ID, NOTICE_ID + 1));

    givenNoticeAndAlarm(sent);
    when(readCountPort.countReaders(List.of(NOTICE_ID))).thenReturn(Map.of(NOTICE_ID, 1L));
    assertThat(service.getNotice(NOTICE_ID).view().readCount()).isEqualTo(1L);
  }

  @Test
  @DisplayName("발송된 공지가 없으면 확인 인원을 읽지 않는다")
  void skipsReadCountsBeforeSend() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));

    assertThat(service.getNotice(NOTICE_ID).view().readCount()).isNull();
    verifyNoInteractions(readCountPort);
  }

  private static OfficialNotice noticeWithId(long id) {
    return new OfficialNotice(
        id,
        "제목",
        "본문",
        AlarmLinkType.NONE,
        null,
        List.of(),
        null,
        NOW.minusDays(1),
        NOW.minusDays(1),
        null,
        null);
  }

  private void givenNoticeAndAlarm(Alarm alarm) {
    givenNoticeAndAlarm(notice("제목", null, null), alarm);
  }

  private void givenNoticeAndAlarm(OfficialNotice notice, Alarm alarm) {
    when(noticePort.findActiveById(NOTICE_ID)).thenReturn(Optional.of(notice));
    when(alarmPort.findFirstSendByNoticeId(NOTICE_ID)).thenReturn(Optional.of(alarm));
    when(alarmPort.findFirstSendByNoticeIdForUpdate(NOTICE_ID)).thenReturn(Optional.of(alarm));
  }

  private static Alarm reserved(LocalDateTime intendedAt) {
    return new Alarm(
        ALARM_ID,
        AlarmStatus.SCHEDULED,
        AlarmType.RESERVED,
        AlarmTarget.all(CURRENT_GENERATION),
        AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
        intendedAt,
        null,
        NOW.minusDays(1),
        NOTICE_ID);
  }

  private static OfficialNotice notice(String title, Long createdBy, Long updatedBy) {
    return notice(title, createdBy, updatedBy, List.of("old.png"));
  }

  private static OfficialNotice notice(
      String title, Long createdBy, Long updatedBy, List<String> imageUrls) {
    return new OfficialNotice(
        NOTICE_ID,
        title,
        "본문",
        AlarmLinkType.NONE,
        null,
        imageUrls,
        null,
        NOW.minusDays(1),
        NOW.minusDays(1),
        createdBy,
        updatedBy);
  }

  private static CreateNoticeCommand createWithTitle(String title) {
    return new CreateNoticeCommand(
        AlarmType.INSTANT,
        title,
        "본문",
        AlarmTargetType.ALL,
        null,
        null,
        null,
        AlarmLinkType.NONE,
        null,
        List.of(),
        null,
        null);
  }

  private static CreateNoticeCommand create(
      AlarmType sendType, AlarmTargetType targetType, String postDate, String postTime) {
    return new CreateNoticeCommand(
        sendType,
        "제목",
        "본문",
        targetType,
        null,
        null,
        null,
        AlarmLinkType.NONE,
        null,
        List.of(),
        postDate,
        postTime);
  }

  private static UpdateNoticeCommand update(String title, String postDate, String postTime) {
    return new UpdateNoticeCommand(
        title, "새 본문", AlarmLinkType.NONE, null, List.of("new.png"), postDate, postTime);
  }

  private static UpdateNoticeCommand updateWithImages(List<String> imageUrls) {
    return new UpdateNoticeCommand("새 제목", "새 본문", AlarmLinkType.NONE, null, imageUrls, null, null);
  }

  private static CreateNoticeCommand createWithImages(List<String> imageUrls) {
    return new CreateNoticeCommand(
        AlarmType.INSTANT,
        "제목",
        "본문",
        AlarmTargetType.ALL,
        null,
        null,
        null,
        AlarmLinkType.NONE,
        null,
        imageUrls,
        null,
        null);
  }

  private static void assertFailure(Runnable action, OfficialNoticeFailure failure) {
    assertThatThrownBy(action::run)
        .isInstanceOf(OfficialNoticeException.class)
        .extracting("error")
        .isEqualTo(failure);
  }

  @Test
  @DisplayName("이미지가 6장을 넘거나 null이 섞이면 S3를 부르기 전에 400으로 거절한다(작성·수정 모두)")
  void rejectsInvalidImagesBeforeS3() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));
    List<String> sevenImages = Collections.nCopies(7, "new.png");
    List<String> withNull = Arrays.asList("new.png", null);

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, updateWithImages(sevenImages), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    assertFailure(
        () -> service.updateNotice(NOTICE_ID, updateWithImages(withNull), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    assertFailure(
        () -> service.createNotice(createWithImages(sevenImages), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    assertFailure(
        () -> service.createNotice(createWithImages(withNull), ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    verifyNoInteractions(imageService);
  }

  @Test
  @DisplayName("작성할 때 링크 검증은 S3를 부르는 이미지 검사보다 먼저다")
  void validatesLinkBeforeImagesOnCreate() {
    CreateNoticeCommand webWithoutLink =
        new CreateNoticeCommand(
            AlarmType.INSTANT,
            "제목",
            "본문",
            AlarmTargetType.ALL,
            null,
            null,
            null,
            AlarmLinkType.WEB,
            null,
            List.of("new.png"),
            null,
            null);

    assertFailure(
        () -> service.createNotice(webWithoutLink, ADMIN_ID),
        OfficialNoticeFailure.INVALID_NOTICE_LINK);
    verifyNoInteractions(imageService, noticePort);
  }

  @Test
  @DisplayName("수정과 삭제는 발송 정보를 잠근 뒤 공지를 읽는다")
  void locksAlarmBeforeReadingNotice() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));

    service.updateNotice(NOTICE_ID, update("새 제목", null, null), ADMIN_ID);
    service.deleteNotice(NOTICE_ID);

    InOrder order = inOrder(alarmPort, noticePort);
    order.verify(alarmPort).findFirstSendByNoticeIdForUpdate(NOTICE_ID);
    order.verify(noticePort).findActiveById(NOTICE_ID);
    order.verify(alarmPort).findFirstSendByNoticeIdForUpdate(NOTICE_ID);
    order.verify(noticePort).findActiveById(NOTICE_ID);
    verify(alarmPort, never()).findFirstSendByNoticeId(NOTICE_ID);
  }
}
