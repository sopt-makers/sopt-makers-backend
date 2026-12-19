package org.sopt.makers.domain.app.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NEWS;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationType.SEND;
import static org.sopt.makers.domain.app.notification.NotificationType.SEND_ALL;
import static org.sopt.makers.domain.app.notification.exception.NotificationFailure.BULK_READ_NOT_ALLOWED_CATEGORY;
import static org.sopt.makers.domain.app.notification.exception.NotificationFailure.NOT_FOUND_NOTIFICATION;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.NotificationType;
import org.sopt.makers.domain.app.notification.RegisterNotificationCommand;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.support.InMemoryNotificationRepositoryPort;
import org.sopt.makers.domain.user.NoticeMemberProfile;
import org.sopt.makers.domain.user.port.AppNotificationUserPort;

@DisplayName("AppNotificationService 테스트")
class AppNotificationServiceTest {

  private InMemoryNotificationRepositoryPort notificationRepositoryPort;
  private AppNotificationService appNotificationService;

  @BeforeEach
  void setUp() {
    notificationRepositoryPort = new InMemoryNotificationRepositoryPort();
    appNotificationService =
        new AppNotificationService(notificationRepositoryPort, new FakeAppNotificationUserPort());
  }

  @Test
  @DisplayName("SEND는 요청에 담긴 유저에게만 알림을 적재한다")
  void registersToRequestedUsersOnly() {
    appNotificationService.register(command(SEND, List.of(1L, 2L), NOTICE, null));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::userId)
        .containsExactlyInAnyOrder(1L, 2L);
  }

  @Test
  @DisplayName("SEND_ALL은 전체 유저에게 알림을 적재한다")
  void registersToAllUsers() {
    appNotificationService.register(command(SEND_ALL, List.of(), NOTICE, null));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::userId)
        .containsExactlyInAnyOrder(1L, 2L, 3L);
  }

  @Test
  @DisplayName("적재된 알림은 읽지 않은 상태로 시작한다")
  void registeredNotificationIsUnread() {
    appNotificationService.register(command(SEND, List.of(1L), NOTICE, null));

    assertThat(appNotificationService.isAllRead(1L)).isFalse();
  }

  @Test
  @DisplayName("수신자가 없으면 아무것도 적재하지 않는다")
  void skipsWhenNoTarget() {
    appNotificationService.register(command(SEND, List.of(), NOTICE, null));

    assertThat(notificationRepositoryPort.findAll()).isEmpty();
  }

  @Test
  @DisplayName("noticeId를 받으면 수신자 행마다 저장한다")
  void storesNoticeIdOnEveryRecipientRow() {
    appNotificationService.register(command(SEND, List.of(1L, 2L), OFFICIAL_NOTICE, 4242L));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::category, Notification::noticeId)
        .containsExactly(tuple(OFFICIAL_NOTICE, 4242L), tuple(OFFICIAL_NOTICE, 4242L));
  }

  @Test
  @DisplayName("SEND_ALL에 noticeId가 있으면 전체 유저 행에 같은 값을 저장한다")
  void storesNoticeIdForAllUsers() {
    appNotificationService.register(command(SEND_ALL, List.of(), OFFICIAL_NOTICE, 4242L));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::noticeId)
        .containsExactly(4242L, 4242L, 4242L);
  }

  @Test
  @DisplayName("noticeId가 없으면 null로 저장한다")
  void storesNullWhenNoticeIdMissing() {
    appNotificationService.register(command(SEND, List.of(1L), NOTICE, null));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::noticeId)
        .containsOnlyNulls();
  }

  @Test
  @DisplayName("공식 공지인데 noticeId가 없을 경우 거절하지 않고 우선 저장한다")
  void storesOfficialNoticeWithoutNoticeId() {
    appNotificationService.register(command(SEND, List.of(1L), OFFICIAL_NOTICE, null));

    assertThat(notificationRepositoryPort.findAll())
        .extracting(Notification::category, Notification::noticeId)
        .containsExactly(tuple(OFFICIAL_NOTICE, null));
  }

  @Test
  @DisplayName("카테고리를 주면 해당 카테고리만 조회한다")
  void filtersByCategory() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n2", NEWS));

    assertThat(appNotificationService.getNotifications(1L, NEWS, 0, 10))
        .extracting(Notification::notificationId)
        .containsExactly("n2");
    assertThat(appNotificationService.getNotifications(1L, null, 0, 10)).hasSize(2);
  }

  @Test
  @DisplayName("카테고리 없이 일괄 읽음 처리하면 공식 공지를 뺀 전부를 읽음 처리한다")
  void marksAllAsReadExceptOfficialNotice() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n2", NEWS));
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    appNotificationService.markAllAsRead(1L, null);

    assertThat(unreadIdsOf(1L)).containsExactly("n3");
  }

  @Test
  @DisplayName("카테고리가 빈 목록이어도 공식 공지를 뺀 전부를 읽음 처리한다")
  void treatsEmptyCategoriesAsOmitted() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    appNotificationService.markAllAsRead(1L, List.of());

    assertThat(unreadIdsOf(1L)).containsExactly("n3");
  }

  @Test
  @DisplayName("카테고리를 주면 그 카테고리만 읽음 처리한다")
  void marksOnlyGivenCategoriesAsRead() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n2", NEWS));
    notificationRepositoryPort.add(notification(2L, "n4", NEWS));

    appNotificationService.markAllAsRead(1L, List.of(NEWS));

    assertThat(unreadIdsOf(1L)).containsExactly("n1");
    assertThat(unreadIdsOf(2L)).containsExactly("n4");
  }

  @Test
  @DisplayName("카테고리에 빈 값이 섞여 있으면 빈 값만 건너뛴다")
  void skipsBlankCategories() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n2", NEWS));

    appNotificationService.markAllAsRead(1L, Arrays.asList(NEWS, null));

    assertThat(unreadIdsOf(1L)).containsExactly("n1");
  }

  @Test
  @DisplayName("카테고리가 빈 값뿐이면 공식 공지를 뺀 전부를 읽음 처리한다")
  void treatsOnlyBlankCategoriesAsOmitted() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    appNotificationService.markAllAsRead(1L, Arrays.asList(null, null));

    assertThat(unreadIdsOf(1L)).containsExactly("n3");
  }

  @Test
  @DisplayName("카테고리에 공식 공지가 있으면 거절하고 다른 카테고리도 바꾸지 않는다")
  void rejectsBulkReadIncludingOfficialNotice() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    assertThatThrownBy(
            () -> appNotificationService.markAllAsRead(1L, List.of(NOTICE, OFFICIAL_NOTICE)))
        .isInstanceOf(NotificationException.class)
        .extracting("error")
        .isEqualTo(BULK_READ_NOT_ALLOWED_CATEGORY);
    assertThat(unreadIdsOf(1L)).containsExactly("n1", "n3");
  }

  @Test
  @DisplayName("공식 공지도 단건 읽음 처리는 할 수 있다")
  void marksOfficialNoticeAsReadOneByOne() {
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    appNotificationService.markAsRead(1L, "n3");

    assertThat(appNotificationService.isAllRead(1L)).isTrue();
  }

  @Test
  @DisplayName("확인하지 않은 공식 공지가 있으면 모두 읽은 상태가 아니다")
  void unreadOfficialNoticeKeepsRedDot() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    notificationRepositoryPort.add(notification(1L, "n3", OFFICIAL_NOTICE));

    appNotificationService.markAllAsRead(1L, null);

    assertThat(appNotificationService.isAllRead(1L)).isFalse();
  }

  @Test
  @DisplayName("이미 읽은 알림을 다시 읽음 처리해도 예외가 발생하지 않는다")
  void markingReadNotificationAgainIsFine() {
    notificationRepositoryPort.add(notification(1L, "n1", NOTICE));
    appNotificationService.markAsRead(1L, "n1");

    appNotificationService.markAsRead(1L, "n1");

    assertThat(appNotificationService.isAllRead(1L)).isTrue();
  }

  @Test
  @DisplayName("다른 유저의 알림은 읽음 처리할 수 없다")
  void cannotReadOthersNotification() {
    notificationRepositoryPort.add(notification(2L, "n1", NOTICE));

    assertThatThrownBy(() -> appNotificationService.markAsRead(1L, "n1"))
        .isInstanceOf(NotificationException.class)
        .extracting("error")
        .isEqualTo(NOT_FOUND_NOTIFICATION);
  }

  @Test
  @DisplayName("없는 알림을 조회하면 NOT_FOUND_NOTIFICATION 예외가 발생한다")
  void throwsWhenNotificationMissing() {
    assertThatThrownBy(() -> appNotificationService.getNotification(1L, "none"))
        .isInstanceOf(NotificationException.class)
        .extracting("error")
        .isEqualTo(NOT_FOUND_NOTIFICATION);
  }

  private List<String> unreadIdsOf(Long userId) {
    return notificationRepositoryPort.findAll().stream()
        .filter(n -> n.userId().equals(userId) && !n.isRead())
        .map(Notification::notificationId)
        .toList();
  }

  private RegisterNotificationCommand command(
      NotificationType type, List<Long> userIds, NotificationCategory category, Long noticeId) {
    return new RegisterNotificationCommand(
        userIds, "alarm-1", "제목", "내용", type, category, null, null, noticeId);
  }

  private Notification notification(
      Long userId, String notificationId, NotificationCategory category) {
    return new Notification(
        null,
        userId,
        notificationId,
        "제목",
        "내용",
        SEND,
        category,
        null,
        null,
        null,
        false,
        null,
        null);
  }

  private static final class FakeAppNotificationUserPort implements AppNotificationUserPort {

    @Override
    public List<Long> findAllUserIds() {
      return List.of(1L, 2L, 3L);
    }

    @Override
    public List<NoticeMemberProfile> findNoticeMemberProfiles(Collection<Long> userIds) {
      return List.of();
    }
  }
}
