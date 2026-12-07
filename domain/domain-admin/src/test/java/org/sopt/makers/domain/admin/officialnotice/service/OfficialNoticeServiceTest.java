package org.sopt.makers.domain.admin.officialnotice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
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
import org.sopt.makers.domain.admin.alarm.port.AlarmInstantSenderPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleDeleterPort;
import org.sopt.makers.domain.admin.alarm.port.AlarmScheduleSenderPort;
import org.sopt.makers.domain.admin.alarm.service.AlarmTargetResolver;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.CreateNoticeCommand;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.UpdateNoticeCommand;

class OfficialNoticeServiceTest {

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final int CURRENT_GENERATION = 37;
  private static final long NOTICE_ID = 7L;
  private static final long ALARM_ID = 20L;

  private final OfficialNoticeRepositoryPort noticePort = mock(OfficialNoticeRepositoryPort.class);
  private final OfficialNoticeImageService imageService = mock(OfficialNoticeImageService.class);
  private final AlarmRepositoryPort alarmPort = mock(AlarmRepositoryPort.class);
  private final AlarmTargetResolver targetResolver = mock(AlarmTargetResolver.class);
  private final AlarmInstantSenderPort instantSender = mock(AlarmInstantSenderPort.class);
  private final AlarmScheduleSenderPort scheduleSender = mock(AlarmScheduleSenderPort.class);
  private final AlarmScheduleDeleterPort scheduleDeleter = mock(AlarmScheduleDeleterPort.class);
  private final OfficialNoticeService service =
      new OfficialNoticeService(
          noticePort,
          imageService,
          alarmPort,
          targetResolver,
          instantSender,
          scheduleSender,
          scheduleDeleter,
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
                      NOW);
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
                      a.noticeId());
            });
    when(targetResolver.resolveTargetIds(any(), anyInt())).thenReturn(List.of("1", "2"));
  }

  @Test
  @DisplayName("즉시 발송은 공지와 발송 정보를 저장한 뒤 noticeId를 실어 보내고 완료로 기록한다")
  void createInstant() {
    long id = service.createNotice(create(AlarmType.INSTANT, AlarmTargetType.ACTIVE, null, null));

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
    verify(targetResolver).resolveTargetIds(any(), ArgumentMatchers.eq(CURRENT_GENERATION));
  }

  @Test
  @DisplayName("예약 발송은 저장 뒤 EventBridge 예약을 만든다")
  void createReserved() {
    service.createNotice(create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-01", "12:30"));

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
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-01", "10:01")),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_TIME);
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-02-30", "10:00")),
        OfficialNoticeFailure.INVALID_NOTICE_SCHEDULE_FORMAT);
    assertFailure(
        () ->
            service.createNotice(
                create(AlarmType.RESERVED, AlarmTargetType.ALL, "2030-01-02", null)),
        OfficialNoticeFailure.INVALID_NOTICE_SEND_TYPE);
    // 일시 검증은 S3를 부르는 이미지 검사보다 먼저다
    verifyNoInteractions(noticePort, scheduleSender, imageService);
  }

  @Test
  @DisplayName("CSV 대상이 비었거나 전체 발송에 파트를 지정하면 거절한다")
  void rejectsInvalidTarget() {
    assertFailure(
        () -> service.createNotice(create(AlarmType.INSTANT, AlarmTargetType.CSV, null, null)),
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
        () -> service.createNotice(partForAll), OfficialNoticeFailure.INVALID_NOTICE_TARGET);
  }

  @Test
  @DisplayName("발송 전 공지를 수정하면 푸시 문구와 시각을 바꾸고 예약을 다시 잡는다")
  void updateBeforeSend() {
    LocalDateTime previous = NOW.plusHours(1);
    givenNoticeAndAlarm(reserved(previous));

    service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "12:00"));

    ArgumentCaptor<Alarm> rescheduled = ArgumentCaptor.forClass(Alarm.class);
    verify(scheduleSender).reschedule(rescheduled.capture(), ArgumentMatchers.eq(previous));
    assertThat(rescheduled.getValue().content().title()).isEqualTo("새 제목");
    assertThat(rescheduled.getValue().intendedAt()).isEqualTo(NOW.withHour(12));
  }

  @Test
  @DisplayName("발송 후 공지를 수정하면 공지 본문만 바꾸고 푸시 문구와 예약은 그대로 둔다")
  void updateAfterSend() {
    Alarm sent = reserved(NOW.minusMinutes(5));
    givenNoticeAndAlarm(sent);

    // 수정 폼이 기존 일시를 그대로 보내도 된다
    service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-01", "09:55"));

    ArgumentCaptor<OfficialNotice> saved = ArgumentCaptor.forClass(OfficialNotice.class);
    verify(noticePort).save(saved.capture());
    assertThat(saved.getValue().title()).isEqualTo("새 제목");
    assertThat(saved.getValue().updatedAt()).isEqualTo(NOW);
    verify(alarmPort, never()).save(any());
    verifyNoInteractions(scheduleSender);
  }

  @Test
  @DisplayName("발송된 공지의 일시를 바꾸면 거절한다")
  void rejectsScheduleChangeAfterSend() {
    givenNoticeAndAlarm(reserved(NOW.minusMinutes(5)));

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", "2030-01-02", "10:00")),
        OfficialNoticeFailure.NOTICE_ALREADY_SENT);
    verify(noticePort, never()).save(any());
  }

  @Test
  @DisplayName("발송 1분 전부터는 수정과 삭제를 막는다")
  void locksBeforeSend() {
    givenNoticeAndAlarm(reserved(NOW.plusSeconds(30)));

    assertFailure(
        () -> service.updateNotice(NOTICE_ID, update("새 제목", null, null)),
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

    assertThat(service.getNotice(NOTICE_ID).status()).isEqualTo(AlarmStatus.COMPLETED);
  }

  @Test
  @DisplayName("이미 붙어 있던 이미지는 수정 검사에서 기존 이미지로 넘긴다")
  void passesAttachedImagesToValidation() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));

    service.updateNotice(NOTICE_ID, update("새 제목", null, null));

    verify(imageService).validate(List.of("new.png"), List.of("old.png"));
  }

  private void givenNoticeAndAlarm(Alarm alarm) {
    when(noticePort.findActiveById(NOTICE_ID))
        .thenReturn(
            Optional.of(
                new OfficialNotice(
                    NOTICE_ID,
                    "제목",
                    "본문",
                    AlarmLinkType.NONE,
                    null,
                    List.of("old.png"),
                    null,
                    NOW.minusDays(1),
                    NOW.minusDays(1))));
    when(alarmPort.findByNoticeId(NOTICE_ID)).thenReturn(Optional.of(alarm));
    when(alarmPort.findByNoticeIdForUpdate(NOTICE_ID)).thenReturn(Optional.of(alarm));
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
        () -> service.updateNotice(NOTICE_ID, updateWithImages(sevenImages)),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    assertFailure(
        () -> service.updateNotice(NOTICE_ID, updateWithImages(withNull)),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    assertFailure(
        () -> service.createNotice(createWithImages(sevenImages)),
        OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    assertFailure(
        () -> service.createNotice(createWithImages(withNull)),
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
        () -> service.createNotice(webWithoutLink), OfficialNoticeFailure.INVALID_NOTICE_LINK);
    verifyNoInteractions(imageService, noticePort);
  }

  @Test
  @DisplayName("수정과 삭제는 발송 정보를 잠근 뒤 공지를 읽는다")
  void locksAlarmBeforeReadingNotice() {
    givenNoticeAndAlarm(reserved(NOW.plusHours(1)));

    service.updateNotice(NOTICE_ID, update("새 제목", null, null));
    service.deleteNotice(NOTICE_ID);

    InOrder order = inOrder(alarmPort, noticePort);
    order.verify(alarmPort).findByNoticeIdForUpdate(NOTICE_ID);
    order.verify(noticePort).findActiveById(NOTICE_ID);
    order.verify(alarmPort).findByNoticeIdForUpdate(NOTICE_ID);
    order.verify(noticePort).findActiveById(NOTICE_ID);
    verify(alarmPort, never()).findByNoticeId(NOTICE_ID);
  }
}
