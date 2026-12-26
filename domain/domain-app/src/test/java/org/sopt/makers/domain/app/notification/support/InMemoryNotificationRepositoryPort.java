package org.sopt.makers.domain.app.notification.support;

import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.sopt.makers.domain.app.notification.NoticeRecipientStatus;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.port.NotificationRepositoryPort;
import org.springframework.data.domain.Pageable;

public final class InMemoryNotificationRepositoryPort implements NotificationRepositoryPort {

  private final List<Notification> store = new ArrayList<>();
  private long sequence = 1L;

  public void add(Notification notification) {
    saveAll(List.of(notification));
  }

  public List<Notification> findAll() {
    return List.copyOf(store);
  }

  @Override
  public Optional<Notification> findByUserIdAndNotificationId(Long userId, String notificationId) {
    return store.stream()
        .filter(n -> n.userId().equals(userId) && n.notificationId().equals(notificationId))
        .findFirst();
  }

  @Override
  public List<Notification> findAllByUserId(Long userId, Pageable pageable) {
    return store.stream().filter(n -> n.userId().equals(userId)).toList();
  }

  @Override
  public List<Notification> findAllByUserIdAndCategory(
      Long userId, NotificationCategory category, Pageable pageable) {
    return store.stream()
        .filter(n -> n.userId().equals(userId) && n.category() == category)
        .toList();
  }

  @Override
  public List<NoticeRecipientStatus> findOfficialNoticeRecipientStatuses(Long noticeId) {
    Map<Long, Long> readCounts = new LinkedHashMap<>();
    store.stream()
        .filter(n -> n.category() == OFFICIAL_NOTICE && Objects.equals(n.noticeId(), noticeId))
        .forEach(n -> readCounts.merge(n.userId(), n.isRead() ? 1L : 0L, Long::sum));
    return readCounts.entrySet().stream()
        .map(entry -> new NoticeRecipientStatus(entry.getKey(), entry.getValue()))
        .toList();
  }

  @Override
  public long countOfficialNoticeReadMembers(Long noticeId) {
    return findOfficialNoticeRecipientStatuses(noticeId).stream()
        .filter(NoticeRecipientStatus::hasRead)
        .count();
  }

  @Override
  public void saveAll(List<Notification> notifications) {
    notifications.forEach(n -> store.add(copy(n, sequence++, n.isRead())));
  }

  @Override
  public int markAsRead(Long userId, String notificationId) {
    Optional<Notification> found = findByUserIdAndNotificationId(userId, notificationId);
    found.ifPresent(this::replaceWithRead);
    return found.isPresent() ? 1 : 0;
  }

  @Override
  public void markAllAsRead(Long userId, Collection<NotificationCategory> categories) {
    store.stream()
        .filter(n -> n.userId().equals(userId) && categories.contains(n.category()))
        .toList()
        .forEach(this::replaceWithRead);
  }

  @Override
  public boolean existsUnreadByUserId(Long userId) {
    return store.stream().anyMatch(n -> n.userId().equals(userId) && !n.isRead());
  }

  @Override
  public void deleteAllByUserId(Long userId) {
    store.removeIf(n -> n.userId().equals(userId));
  }

  private void replaceWithRead(Notification notification) {
    store.set(store.indexOf(notification), copy(notification, notification.id(), true));
  }

  private Notification copy(Notification notification, Long id, boolean isRead) {
    return new Notification(
        id,
        notification.userId(),
        notification.notificationId(),
        notification.title(),
        notification.content(),
        notification.type(),
        notification.category(),
        notification.deepLink(),
        notification.webLink(),
        notification.noticeId(),
        isRead,
        null,
        null);
  }
}
