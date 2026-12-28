package org.sopt.makers.storage.db.app.notification.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NEWS;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.app.notification.NoticeRecipientStatus;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.NotificationType;
import org.sopt.makers.storage.support.AppNotificationJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = AppNotificationJpaTestConfig.class)
@Import(AppNotificationRepositoryAdapter.class)
class AppNotificationRepositoryAdapterTest {

  private static final Long NOTICE_ID = 4242L;
  private static final Long OTHER_NOTICE_ID = 4243L;

  @Autowired private AppNotificationRepositoryAdapter adapter;

  @Test
  @DisplayName("noticeId를 저장하고 그대로 읽어 온다")
  void savesNoticeId() {
    adapter.saveAll(
        List.of(
            notification(1L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(1L, "n2", NEWS, null, false)));

    assertThat(adapter.findAllByUserId(1L, PageRequest.of(0, 10)))
        .extracting(Notification::notificationId, Notification::noticeId)
        .containsExactlyInAnyOrder(tuple("n1", NOTICE_ID), tuple("n2", null));
  }

  @Test
  @DisplayName("일괄 읽음 처리는 받은 카테고리의 내 알림만 바꾼다")
  void marksOnlyGivenCategoriesOfUserAsRead() {
    adapter.saveAll(
        List.of(
            notification(1L, "n1", NOTICE, null, false),
            notification(1L, "n2", NEWS, null, false),
            notification(1L, "n3", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(2L, "n4", NEWS, null, false)));

    adapter.markAllAsRead(1L, List.of(NEWS));

    assertThat(adapter.findAllByUserId(1L, PageRequest.of(0, 10)))
        .extracting(Notification::notificationId, Notification::isRead)
        .containsExactlyInAnyOrder(tuple("n1", false), tuple("n2", true), tuple("n3", false));
    assertThat(adapter.existsUnreadByUserId(2L)).isTrue();
  }

  @Test
  @DisplayName("공지의 수신자마다 읽은 알림 수를 한 줄로 묶어 준다")
  void groupsRecipientStatusesByUser() {
    adapter.saveAll(
        List.of(
            notification(1L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(2L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(2L, "n2", OFFICIAL_NOTICE, NOTICE_ID, true),
            notification(3L, "n1", OFFICIAL_NOTICE, NOTICE_ID, true)));

    assertThat(adapter.findOfficialNoticeRecipientStatuses(NOTICE_ID))
        .containsExactlyInAnyOrder(
            new NoticeRecipientStatus(1L, 0),
            new NoticeRecipientStatus(2L, 1),
            new NoticeRecipientStatus(3L, 1));
  }

  @Test
  @DisplayName("다른 공지와 공식 공지가 아닌 알림은 수신 기록으로 세지 않는다")
  void ignoresOtherNoticeAndOtherCategory() {
    adapter.saveAll(
        List.of(
            notification(1L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(2L, "n2", OFFICIAL_NOTICE, OTHER_NOTICE_ID, true),
            notification(3L, "n3", NOTICE, NOTICE_ID, true),
            notification(4L, "n4", NEWS, null, true)));

    assertThat(adapter.findOfficialNoticeRecipientStatuses(NOTICE_ID))
        .containsExactly(new NoticeRecipientStatus(1L, 0));
  }

  @Test
  @DisplayName("그 공지의 알림 기록이 없으면 아무것도 돌려주지 않는다")
  void returnsNothingWhenNoticeHasNoRecipient() {
    adapter.saveAll(
        List.of(
            notification(1L, "n2", OFFICIAL_NOTICE, OTHER_NOTICE_ID, false),
            notification(1L, "n3", NOTICE, NOTICE_ID, false)));

    assertThat(adapter.findOfficialNoticeRecipientStatuses(NOTICE_ID)).isEmpty();
  }

  @Test
  @DisplayName("공지를 읽은 유저를 한 번씩만 세고 확인 멤버 조회의 읽은 인원과 같다")
  void countsEachReadMemberOnce() {
    adapter.saveAll(
        List.of(
            notification(1L, "n1", OFFICIAL_NOTICE, NOTICE_ID, true),
            notification(1L, "n2", OFFICIAL_NOTICE, NOTICE_ID, true),
            notification(1L, "n3", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(2L, "n1", OFFICIAL_NOTICE, NOTICE_ID, true),
            notification(7L, "n1", OFFICIAL_NOTICE, NOTICE_ID, true),
            notification(3L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false),
            notification(4L, "n4", OFFICIAL_NOTICE, OTHER_NOTICE_ID, true),
            notification(5L, "n5", NOTICE, NOTICE_ID, true),
            notification(6L, "n6", OFFICIAL_NOTICE, null, true)));

    long readCount = adapter.countOfficialNoticeReadMembers(NOTICE_ID);

    assertThat(readCount)
        .isEqualTo(3L)
        .isEqualTo(
            adapter.findOfficialNoticeRecipientStatuses(NOTICE_ID).stream()
                .filter(NoticeRecipientStatus::hasRead)
                .count());
  }

  @Test
  @DisplayName("읽은 유저가 없거나 알림 기록이 없으면 확인 인원은 0이다")
  void countsZeroWhenNobodyRead() {
    adapter.saveAll(List.of(notification(1L, "n1", OFFICIAL_NOTICE, NOTICE_ID, false)));

    assertThat(adapter.countOfficialNoticeReadMembers(NOTICE_ID)).isZero();
    assertThat(adapter.countOfficialNoticeReadMembers(OTHER_NOTICE_ID)).isZero();
  }

  private Notification notification(
      Long userId,
      String notificationId,
      NotificationCategory category,
      Long noticeId,
      boolean isRead) {
    return new Notification(
        null,
        userId,
        notificationId,
        "제목",
        "내용",
        NotificationType.SEND,
        category,
        null,
        null,
        noticeId,
        isRead,
        null,
        null);
  }
}
