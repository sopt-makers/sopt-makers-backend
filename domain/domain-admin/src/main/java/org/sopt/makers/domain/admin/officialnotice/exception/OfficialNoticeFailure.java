package org.sopt.makers.domain.admin.officialnotice.exception;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.FailureCode;

/** 메시지는 어드민 화면과 앱 응답에 그대로 나간다. 레거시 operation과 같은 문구다. */
@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum OfficialNoticeFailure implements FailureCode {
  INVALID_NOTICE_IMAGE_COUNT(400, "공지 이미지는 최대 6장까지 첨부할 수 있습니다."),
  INVALID_NOTICE_IMAGE_URL(400, "업로드하지 않은 이미지 주소입니다."),
  INVALID_NOTICE_IMAGE_TYPE(400, "지원하지 않는 이미지 형식입니다. (png, jpeg, webp)"),
  INVALID_NOTICE_IMAGE_SIZE(400, "공지 이미지는 1장당 1MB 이하여야 합니다."),
  INVALID_NOTICE_LINK(400, "링크 종류와 링크 주소가 맞지 않습니다."),
  INVALID_NOTICE_SEND_TYPE(400, "예약 발송에는 발송 일시가 필요합니다."),
  INVALID_NOTICE_SCHEDULE_FORMAT(400, "발송 일시 형식이 맞지 않습니다."),
  INVALID_NOTICE_SCHEDULE_TIME(400, "발송 일시는 지금으로부터 1분 뒤보다 늦어야 합니다."),
  INVALID_NOTICE_TITLE_LENGTH(400, "공지 제목은 20자까지 쓸 수 있습니다."),
  INVALID_NOTICE_SCHEDULE_TIME_WINDOW(400, "예약 발송은 08:00부터 20:59까지만 할 수 있습니다."),
  INVALID_NOTICE_TARGET_COUNT_TYPE(400, "CSV 대상 인원은 첨부한 목록의 인원입니다. 인원 조회는 활동 회원과 전체 발송만 받습니다."),
  INVALID_NOTICE_TARGET(400, "발송 대상이 올바르지 않습니다. CSV는 대상이 필요하고, 전체 발송에는 파트를 지정할 수 없습니다."),
  NOTICE_ALREADY_SENT(400, "예약 시각이 지난 공지는 발송 일시를 바꿀 수 없습니다."),
  NOTICE_NOT_SENT(400, "발송되지 않은 공지는 리마인드할 수 없습니다."),
  NOTICE_SENDING_SOON(400, "발송 1분 전부터는 수정하거나 삭제할 수 없습니다. 발송 뒤에 수정해 주세요."),
  NOT_FOUND_NOTICE(404, "공지가 존재하지 않습니다.");

  private final int statusCode;
  private final String message;
}
