package org.sopt.makers.api.controller.admin.officialnotice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.CreateNoticeCommand;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.UpdateNoticeCommand;

/** 레거시 operation 공지 API와 같은 요청 형식이다. 바꾸면 어드민 웹과 레거시 구현을 함께 바꿔야 한다. */
public sealed interface AdminOfficialNoticeRequest
    permits AdminOfficialNoticeRequest.ImageUploadUrlRequest,
        AdminOfficialNoticeRequest.CreateRequest,
        AdminOfficialNoticeRequest.UpdateRequest {

  record ImageUploadUrlRequest(
      @Schema(
              description = "올릴 이미지들의 Content-Type. image/png, image/jpeg, image/webp",
              example = "[\"image/png\"]")
          @NotEmpty
          @Size(max = 6)
          List<@NotBlank String> contentTypes)
      implements AdminOfficialNoticeRequest {}

  record CreateRequest(
      @Schema(description = "발송 방식. INSTANT(즉시), RESERVED(예약)", example = "INSTANT") @NotNull
          AlarmType sendType,
      @Schema(description = "공지 제목. 푸시 제목으로도 쓰인다", example = "36기 OT 안내") @NotBlank @Size(max = 255)
          String title,
      @Schema(description = "공지 본문. 푸시 내용에는 앞 100자(넘으면 97자 + ...)만 쓰인다") @NotBlank String content,
      @Schema(description = "발송 대상. ALL(전체 회원), ACTIVE(활동 회원), CSV", example = "ACTIVE") @NotNull
          AlarmTargetType targetType,
      @Schema(description = "발송 파트. ACTIVE일 때 쓴다(비우면 전체). ALL 발송에는 지정하지 않는다", example = "ALL")
          AlarmTargetPart part,
      @Schema(
              description =
                  "발송 기수(목록 표시·기수 필터용, 비우면 현재 기수). 활동 회원(ACTIVE) 대상은 이 값과 관계없이 현재 기수로 계산한다",
              example = "36")
          Integer createdGeneration,
      @Schema(description = "CSV 대상 사용자 ID 목록") List<String> targetList,
      @Schema(description = "링크 종류. WEB, APP, NONE", example = "NONE") @NotNull
          AlarmLinkType linkType,
      @Schema(description = "링크 주소. linkType이 WEB/APP이면 필수") String link,
      @Schema(description = "이미지 URL 목록(최대 6장, 순서대로 표시). 업로드 URL 발급 응답의 imageUrl을 넣는다")
          List<String> imageUrls,
      @Schema(description = "예약 발송 날짜(yyyy-MM-dd). RESERVED이면 필수", example = "2026-12-01")
          String postDate,
      @Schema(description = "예약 발송 시각(HH:mm). RESERVED이면 필수", example = "10:00") String postTime)
      implements AdminOfficialNoticeRequest {

    public boolean isReserved() {
      return AlarmType.RESERVED.equals(sendType);
    }

    public CreateNoticeCommand toCommand() {
      return new CreateNoticeCommand(
          sendType,
          title,
          content,
          targetType,
          part,
          createdGeneration,
          targetList,
          linkType,
          link,
          imageUrls,
          postDate,
          postTime);
    }
  }

  /**
   * 공지 수정. 발송 대상은 바꿀 수 없다. 발송 전 공지는 기존 일시를 그대로 보내도 변경으로 보지 않는다. 발송된 공지(예약 시각이 지난 공지 포함)에는 일시를 보내지
   * 않는다. 하나라도 오면 값과 관계없이 400(NOTICE_ALREADY_SENT)이다.
   */
  record UpdateRequest(
      @NotBlank @Size(max = 255) String title,
      @NotBlank String content,
      @NotNull AlarmLinkType linkType,
      String link,
      @Schema(description = "최종 이미지 URL 목록(최대 6장). 빠진 이미지는 공지에서 빠진다") List<String> imageUrls,
      @Schema(description = "예약 발송 날짜(yyyy-MM-dd). 발송 전 공지에만 보낸다. 발송된 공지에 보내면 400") String postDate,
      @Schema(description = "예약 발송 시각(HH:mm). 발송 전 공지에만 보낸다. 발송된 공지에 보내면 400") String postTime)
      implements AdminOfficialNoticeRequest {

    public UpdateNoticeCommand toCommand() {
      return new UpdateNoticeCommand(title, content, linkType, link, imageUrls, postDate, postTime);
    }
  }
}
