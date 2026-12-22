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
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeAuthor;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeDetailView;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeListResult;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeView;

/** 레거시 operation 공지 API와 같은 응답 형식이다. 수정 폼에 그대로 채울 수 있도록 enum은 이름으로 내려준다. */
public sealed interface AdminOfficialNoticeResponse
    permits AdminOfficialNoticeResponse.NoticeCreated,
        AdminOfficialNoticeResponse.ImageUploadUrls,
        AdminOfficialNoticeResponse.NoticeDetail,
        AdminOfficialNoticeResponse.NoticeList,
        AdminOfficialNoticeResponse.TargetCount {

  String STATUS_DESCRIPTION = "조회 시각 기준 상태. 예약 시각이 지난 예약은 push의 상태 콜백이 없어도 COMPLETED로 준다";
  String SEND_AT_DESCRIPTION =
      "push가 발송 완료를 알려 온 시각. status가 COMPLETED인데 null이면 발송 확인이 안 된 것이다(콜백 지연·실패, push 거절 등)";
  String TARGET_COUNT_DESCRIPTION = "발송 대상 인원(저장한 대상 수). 전체 발송(ALL)은 서버가 수신자 수를 정할 수 없어 null";
  String EDITED_AFTER_SEND_DESCRIPTION =
      "첫 발송이 나간 뒤 공지 내용을 수정했는지(updatedAt > intendedAt). 리마인드는 수정으로 보지 않는다";
  String READ_COUNT_DESCRIPTION =
      "확인 인원. 첫 발송이나 리마인드의 앱 알림함 알림을 하나라도 읽은 사용자 수."
          + " 읽은 사람이 없으면 0, 발송 전(SCHEDULED)·실패(FAILED)면 null."
          + " 알림함 등록에 실패한 발송의 수신자는 세지 못한다."
          + " 전체 발송(ALL)도 세지만 분모 targetCount는 null";
  String REMINDER_COUNT_DESCRIPTION = "리마인드 발송 횟수";
  String LAST_REMINDED_AT_DESCRIPTION = "마지막 리마인드 시각. 리마인드가 없으면 null";

  /**
   * @param id 공지 ID
   */
  record NoticeCreated(long id) implements AdminOfficialNoticeResponse {}

  record TargetCount(
      @Schema(description = "발송 대상 인원. 전체 발송(ALL)은 서버가 수신자 수를 정할 수 없어 null") Integer targetCount)
      implements AdminOfficialNoticeResponse {}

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
      @Schema(description = TARGET_COUNT_DESCRIPTION) Integer targetCount,
      @Schema(description = READ_COUNT_DESCRIPTION) Long readCount,
      LocalDateTime intendedAt,
      @Schema(description = SEND_AT_DESCRIPTION) LocalDateTime sendAt,
      @Schema(description = EDITED_AFTER_SEND_DESCRIPTION) boolean editedAfterSend,
      @Schema(description = REMINDER_COUNT_DESCRIPTION) long reminderCount,
      @Schema(description = LAST_REMINDED_AT_DESCRIPTION) LocalDateTime lastRemindedAt,
      @Schema(description = "작성한 관리자. 작성자를 기록하기 전에 만든 공지나 지워진 계정이면 null") NoticeAdmin createdBy,
      @Schema(
              description =
                  "마지막으로 수정한 관리자(발송 전 공지의 일시만 바꾼 경우 포함). 작성 때는 작성자와 같다."
                      + " 작성자를 기록하기 전에 만든 공지나 지워진 계정이면 null."
                      + " 수정 이력이 있는지는 updatedAt != createdAt으로 판단한다(작성 때 둘은 같은 값이다)")
          NoticeAdmin updatedBy,
      LocalDateTime createdAt,
      LocalDateTime updatedAt)
      implements AdminOfficialNoticeResponse {

    public static NoticeDetail from(NoticeDetailView detail) {
      NoticeView view = detail.view();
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
          view.targetCount(),
          view.readCount(),
          alarm.intendedAt(),
          alarm.sendAt(),
          view.editedAfterSend(),
          view.reminders().count(),
          view.reminders().lastRemindedAt(),
          NoticeAdmin.from(detail.createdBy()),
          NoticeAdmin.from(detail.updatedBy()),
          notice.createdAt(),
          notice.updatedAt());
    }
  }

  record NoticeAdmin(long id, String name) {

    static NoticeAdmin from(NoticeAuthor author) {
      return author == null ? null : new NoticeAdmin(author.id(), author.name());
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
        @Schema(description = "공지 본문(목록 미리보기)") String content,
        @Schema(description = STATUS_DESCRIPTION) AlarmStatus status,
        AlarmType sendType,
        AlarmTargetType targetType,
        AlarmTargetPart targetPart,
        Integer targetGeneration,
        @Schema(description = TARGET_COUNT_DESCRIPTION) Integer targetCount,
        @Schema(description = READ_COUNT_DESCRIPTION) Long readCount,
        LocalDateTime intendedAt,
        @Schema(description = SEND_AT_DESCRIPTION) LocalDateTime sendAt,
        @Schema(description = EDITED_AFTER_SEND_DESCRIPTION) boolean editedAfterSend,
        @Schema(description = REMINDER_COUNT_DESCRIPTION) long reminderCount,
        @Schema(description = LAST_REMINDED_AT_DESCRIPTION) LocalDateTime lastRemindedAt,
        LocalDateTime createdAt) {

      private static NoticeSummary from(NoticeView view) {
        OfficialNotice notice = view.notice();
        Alarm alarm = view.alarm();
        return new NoticeSummary(
            notice.id(),
            notice.title(),
            notice.content(),
            view.status(),
            alarm.type(),
            alarm.target().targetType(),
            alarm.target().targetPart(),
            alarm.target().generation(),
            view.targetCount(),
            view.readCount(),
            alarm.intendedAt(),
            alarm.sendAt(),
            view.editedAfterSend(),
            view.reminders().count(),
            view.reminders().lastRemindedAt(),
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
