package org.sopt.makers.domain.app.notification.service;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.RegisterNotificationCommand;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.exception.NotificationFailure;
import org.sopt.makers.domain.app.notification.port.NotificationRepositoryPort;
import org.sopt.makers.domain.user.port.AppNotificationUserPort;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppNotificationService {

  private static final Set<NotificationCategory> BULK_READ_EXCLUDED =
      Collections.unmodifiableSet(EnumSet.of(NotificationCategory.OFFICIAL_NOTICE));
  private static final Set<NotificationCategory> BULK_READABLE_CATEGORIES =
      Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.copyOf(BULK_READ_EXCLUDED)));

  private final NotificationRepositoryPort notificationRepositoryPort;
  private final AppNotificationUserPort appNotificationUserPort;

  public Notification getNotification(Long userId, String notificationId) {
    return notificationRepositoryPort
        .findByUserIdAndNotificationId(userId, notificationId)
        .orElseThrow(() -> new NotificationException(NotificationFailure.NOT_FOUND_NOTIFICATION));
  }

  public List<Notification> getNotifications(
      Long userId, NotificationCategory category, int page, int size) {
    Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    return category == null
        ? notificationRepositoryPort.findAllByUserId(userId, pageable)
        : notificationRepositoryPort.findAllByUserIdAndCategory(userId, category, pageable);
  }

  @Transactional
  public void register(RegisterNotificationCommand command) {
    if (command.isOfficialNoticeWithoutNoticeId()) {
      log.warn("공식 공지 알림에 noticeId가 없습니다. notificationId={}", command.notificationId());
    }
    List<Long> targetUserIds =
        command.isSendAll() ? appNotificationUserPort.findAllUserIds() : command.userIds();
    if (targetUserIds.isEmpty()) {
      return;
    }
    notificationRepositoryPort.saveAll(
        targetUserIds.stream().map(userId -> Notification.create(userId, command)).toList());
  }

  @Transactional
  public void markAsRead(Long userId, String notificationId) {
    if (notificationRepositoryPort.markAsRead(userId, notificationId) == 0) {
      throw new NotificationException(NotificationFailure.NOT_FOUND_NOTIFICATION);
    }
  }

  @Transactional
  public void markAllAsRead(Long userId, List<NotificationCategory> categories) {
    notificationRepositoryPort.markAllAsRead(userId, bulkReadTargets(categories));
  }

  private Set<NotificationCategory> bulkReadTargets(List<NotificationCategory> categories) {
    if (categories == null) {
      return BULK_READABLE_CATEGORIES;
    }

    Set<NotificationCategory> requested =
        categories.stream()
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(NotificationCategory.class)));

    if (requested.isEmpty()) {
      return BULK_READABLE_CATEGORIES;
    }
    if (!Collections.disjoint(requested, BULK_READ_EXCLUDED)) {
      throw new NotificationException(NotificationFailure.BULK_READ_NOT_ALLOWED_CATEGORY);
    }
    return requested;
  }

  public boolean isAllRead(Long userId) {
    return !notificationRepositoryPort.existsUnreadByUserId(userId);
  }

  @Transactional
  public void deleteAllByUserId(Long userId) {
    notificationRepositoryPort.deleteAllByUserId(userId);
  }
}
