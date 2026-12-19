package org.sopt.makers.domain.app.notification;

public record NoticeRecipientStatus(Long userId, long readCount) {

  public boolean hasRead() {
    return readCount > 0;
  }
}
