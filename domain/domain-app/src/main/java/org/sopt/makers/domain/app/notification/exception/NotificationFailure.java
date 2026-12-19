package org.sopt.makers.domain.app.notification.exception;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.FailureCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum NotificationFailure implements FailureCode {
  BULK_READ_NOT_ALLOWED_CATEGORY(400, "일괄 읽음 처리할 수 없는 알림 카테고리입니다."),
  NOT_FOUND_NOTIFICATION(404, "존재하지 않는 알림입니다.");

  private final int statusCode;
  private final String message;
}
