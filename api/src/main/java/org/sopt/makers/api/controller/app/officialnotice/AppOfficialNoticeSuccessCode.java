package org.sopt.makers.api.controller.app.officialnotice;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.SuccessCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum AppOfficialNoticeSuccessCode implements SuccessCode {
  SUCCESS_GET_NOTICE(200, "공지 상세 조회 성공");

  private final int statusCode;
  private final String message;
}
