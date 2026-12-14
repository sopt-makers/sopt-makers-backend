package org.sopt.makers.api.controller.admin.officialnotice;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.SuccessCode;

/** 레거시 operation 공지 API와 같은 상태 코드와 메시지다. */
@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum AdminOfficialNoticeSuccessCode implements SuccessCode {
  SUCCESS_GET_NOTICE(200, "공지 상세 조회 성공"),
  SUCCESS_GET_NOTICES(200, "공지 리스트 조회 성공"),
  SUCCESS_UPDATE_NOTICE(200, "공지 수정 성공"),
  SUCCESS_DELETE_NOTICE(200, "공지 삭제 성공"),
  SUCCESS_CREATE_NOTICE_IMAGE_UPLOAD_URL(200, "공지 이미지 업로드 URL 발급 성공"),
  SUCCESS_GET_NOTICE_TARGET_COUNT(200, "공지 발송 대상 인원 조회 성공"),
  SUCCESS_SEND_NOTICE(201, "공지 즉시 발송 성공"),
  SUCCESS_SCHEDULE_NOTICE(201, "공지 예약 발송 성공"),
  SUCCESS_SEND_NOTICE_REMINDER(201, "공지 리마인드 발송 성공");

  private final int statusCode;
  private final String message;
}
