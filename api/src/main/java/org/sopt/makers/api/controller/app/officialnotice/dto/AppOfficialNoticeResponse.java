package org.sopt.makers.api.controller.app.officialnotice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;

/** 앱 공지 상세. 레거시 operation과 같은 형식이다. 필드를 바꾸면 앱팀 계약과 레거시 구현을 함께 바꿔야 한다. */
public record AppOfficialNoticeResponse(
    long id,
    String title,
    String content,
    @Schema(description = "WEB, APP, NONE") AlarmLinkType linkType,
    @Schema(description = "linkType이 NONE이면 null") String link,
    @Schema(description = "displayOrder 오름차순") List<Image> images,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {

  public static AppOfficialNoticeResponse from(OfficialNotice notice) {
    List<String> urls = notice.imageUrls();
    return new AppOfficialNoticeResponse(
        notice.id(),
        notice.title(),
        notice.content(),
        notice.linkType(),
        notice.linkPath(),
        IntStream.range(0, urls.size()).mapToObj(i -> new Image(urls.get(i), i + 1)).toList(),
        notice.createdAt(),
        notice.updatedAt());
  }

  /**
   * @param displayOrder 1부터
   */
  public record Image(String url, int displayOrder) {}
}
