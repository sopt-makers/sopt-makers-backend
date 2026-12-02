package org.sopt.makers.api.controller.admin.officialnotice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeImageService.IssuedUploadUrl;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeListResult;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeView;

/** 레거시 operation 공지 API와 같은 응답 형식이다. 수정 폼에 그대로 채울 수 있도록 enum은 이름으로 내려준다. */
public sealed interface AdminOfficialNoticeResponse
    permits AdminOfficialNoticeResponse.NoticeCreated,
        AdminOfficialNoticeResponse.ImageUploadUrls,
        AdminOfficialNoticeResponse.NoticeDetail,
        AdminOfficialNoticeResponse.NoticeList {

  String STATUS_DESCRIPTION = "조회 시각 기준 상태. 예약 시각이 지난 예약은 push의 상태 콜백이 없어도 COMPLETED로 준다";
  String SEND_AT_DESCRIPTION =
      "push가 발송 완료를 알려 온 시각. status가 COMPLETED인데 null이면 발송 확인이 안 된 것이다(콜백 지연·실패, push 거절 등)";

  /**
   * @param id 공지 ID
   */
  record NoticeCreated(long id) implements AdminOfficialNoticeResponse {}

  record ImageUploadUrls(List<UploadUrl> images) implements AdminOfficialNoticeResponse {

    public static ImageUploadUrls from(List<IssuedUploadUrl> urls) {
      return new ImageUploadUrls(
          urls.stream()
              .map(url -> new UploadUrl(url.uploadUrl(), url.imageUrl(), url.contentType()))
              .toList());
    }

    public record UploadUrl(
        @Schema(description = "PUT으로 업로드할 presigned URL. 20분간 유효하고, 요청한 Content-Type 헤더를 같이 보내야 한다")
            String uploadUrl,
        @Schema(description = "업로드 뒤 공지 작성·수정 요청의 imageUrls에 넣을 주소. 1장당 1MB 이하여야 한다")
            String imageUrl,
        String contentType) {}
  }

  record NoticeDetail(
      long id,
      String title,
      String content,
      AlarmLinkType linkType,
      String link,
      List<NoticeImage> images,
      @Schema(description = STATUS_DESCRIPTION) AlarmStatus status,
      AlarmType sendType,
      AlarmTargetType targetType,
      AlarmTargetPart targetPart,
      Integer targetGeneration,
      LocalDateTime intendedAt,
      @Schema(description = SEND_AT_DESCRIPTION) LocalDateTime sendAt,
      LocalDateTime createdAt,
      LocalDateTime updatedAt)
      implements AdminOfficialNoticeResponse {

    public static NoticeDetail from(NoticeView view) {
      OfficialNotice notice = view.notice();
      Alarm alarm = view.alarm();
      return new NoticeDetail(
          notice.id(),
          notice.title(),
          notice.content(),
          notice.linkType(),
          notice.linkPath(),
          NoticeImage.listOf(notice.imageUrls()),
          view.status(),
          alarm.type(),
          alarm.target().targetType(),
          alarm.target().targetPart(),
          alarm.target().generation(),
          alarm.intendedAt(),
          alarm.sendAt(),
          notice.createdAt(),
          notice.updatedAt());
    }
  }

  record NoticeList(List<NoticeSummary> notices, int totalCount)
      implements AdminOfficialNoticeResponse {

    public static NoticeList from(NoticeListResult result) {
      return new NoticeList(
          result.notices().stream().map(NoticeSummary::from).toList(), result.totalCount());
    }

    public record NoticeSummary(
        long id,
        String title,
        @Schema(description = STATUS_DESCRIPTION) AlarmStatus status,
        AlarmType sendType,
        AlarmTargetType targetType,
        AlarmTargetPart targetPart,
        Integer targetGeneration,
        LocalDateTime intendedAt,
        @Schema(description = SEND_AT_DESCRIPTION) LocalDateTime sendAt,
        LocalDateTime createdAt) {

      private static NoticeSummary from(NoticeView view) {
        OfficialNotice notice = view.notice();
        Alarm alarm = view.alarm();
        return new NoticeSummary(
            notice.id(),
            notice.title(),
            view.status(),
            alarm.type(),
            alarm.target().targetType(),
            alarm.target().targetPart(),
            alarm.target().generation(),
            alarm.intendedAt(),
            alarm.sendAt(),
            notice.createdAt());
      }
    }
  }

  /**
   * @param displayOrder 1부터. DB의 official_notice_images.display_order와 같은 값이다
   */
  record NoticeImage(String url, int displayOrder) {

    public static List<NoticeImage> listOf(List<String> imageUrls) {
      return IntStream.range(0, imageUrls.size())
          .mapToObj(index -> new NoticeImage(imageUrls.get(index), index + 1))
          .toList();
    }
  }
}
