package org.sopt.makers.storage.db.app.notification.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NEWS;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
