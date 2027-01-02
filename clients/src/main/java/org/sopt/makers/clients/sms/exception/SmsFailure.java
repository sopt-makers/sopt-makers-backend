package org.sopt.makers.clients.sms.exception;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.FailureCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum SmsFailure implements FailureCode {
  UNSUPPORTED_CHARACTER(400, "문자로 보낼 수 없는 글자가 포함되어 있습니다. 내용을 수정한 뒤 다시 시도해주세요."),
  SMS_SEND_FAILED(500, "SMS 발송에 실패했습니다.");

  private final int statusCode;
  private final String message;

  @Override
  public int getStatusCode() {
    return statusCode;
  }
}
