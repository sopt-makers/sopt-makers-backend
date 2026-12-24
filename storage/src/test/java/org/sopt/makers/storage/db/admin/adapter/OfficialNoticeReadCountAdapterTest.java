package org.sopt.makers.storage.db.admin.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.app.notification.NoticeRecipientStatus;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.NotificationType;
import org.sopt.makers.storage.config.QuerydslConfig;
import org.sopt.makers.storage.db.app.notification.adapter.AppNotificationRepositoryAdapter;
import org.sopt.makers.storage.db.app.notification.entity.AppNotificationEntity;
import org.sopt.makers.storage.support.AppNotificationJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = AppNotificationJpaTestConfig.class)
@Import({
  QuerydslConfig.class,
  OfficialNoticeReadCountAdapter.class,
  AppNotificationRepositoryAdapter.class
})
class OfficialNoticeReadCountAdapterTest {

  private static final long NOTICE_ID = 7L;
  private static final long OTHER_NOTICE_ID = 8L;

  @Autowired private TestEntityManager entityManager;
  @Autowired private OfficialNoticeReadCountAdapter adapter;
  @Autowired private AppNotificationRepositoryAdapter appAdapter;

  @Test
  @DisplayName("공지별로 알림을 하나라도 읽은 사용자를 한 번씩 센다")
  void countsDistinctReaders() {
    // 사용자 1: 첫 발송과 리마인드를 모두 읽음, 2: 리마인드만 읽음, 3: 읽지 않음
    persist(1L, "first-1", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(1L, "remind-1", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(2L, "first-2", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, false);
    persist(2L, "remind-2", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(3L, "first-3", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, false);
    persist(1L, "other-1", NotificationCategory.OFFICIAL_NOTICE, OTHER_NOTICE_ID, true);

    assertThat(adapter.countReaders(List.of(NOTICE_ID, OTHER_NOTICE_ID)))
        .containsOnly(entry(NOTICE_ID, 2L), entry(OTHER_NOTICE_ID, 1L));
  }

  @Test
  @DisplayName("읽은 사람이 없는 공지, 다른 카테고리 알림, 요청하지 않은 공지는 결과에 없다")
  void excludesUnreadOtherCategoriesAndOtherNotices() {
    persist(1L, "unread", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, false);
    persist(2L, "news", NotificationCategory.NEWS, NOTICE_ID, true);
    persist(3L, "other", NotificationCategory.OFFICIAL_NOTICE, OTHER_NOTICE_ID, true);

    assertThat(adapter.countReaders(List.of(NOTICE_ID))).isEmpty();
    assertThat(adapter.countReaders(List.of())).isEmpty();
  }

  @Test
  @DisplayName("앱의 확인 멤버 조회와 확인 인원이 같다")
  void matchesAppReadMembers() {
    persist(1L, "first-1", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(1L, "remind-1", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, false);
    persist(2L, "first-2", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(2L, "remind-2", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, true);
    persist(3L, "first-3", NotificationCategory.OFFICIAL_NOTICE, NOTICE_ID, false);
    persist(4L, "news-4", NotificationCategory.NEWS, NOTICE_ID, true);

    long appReaders =
        appAdapter.findOfficialNoticeRecipientStatuses(NOTICE_ID).stream()
            .filter(NoticeRecipientStatus::hasRead)
            .count();

    assertThat(appReaders).isEqualTo(2);
    assertThat(adapter.countReaders(List.of(NOTICE_ID))).containsOnly(entry(NOTICE_ID, appReaders));
  }

  private void persist(
      long userId,
      String notificationId,
      NotificationCategory category,
      long noticeId,
      boolean isRead) {
    entityManager.persist(
        AppNotificationEntity.from(
            new Notification(
                null,
                userId,
                notificationId,
                "공지",
                "본문",
                NotificationType.SEND,
                category,
                null,
                null,
                noticeId,
                isRead,
                null,
                null)));
    entityManager.flush();
  }
}
