package org.sopt.makers.domain.admin.officialnotice;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;

/**
 * 임원진 공식 공지. 앱 알림함에서 눌렀을 때 보이는 본문과 이미지다. 발송 정보(대상, 시각, 푸시 문구)는 alarms가 notice_id로 참조한다.
 *
 * @param imageUrls 보여줄 순서대로. DB에는 display_order 1부터 저장한다
 */
public record OfficialNotice(
    Long id,
    String title,
    String content,
    AlarmLinkType linkType,
    String linkPath,
    List<String> imageUrls,
    LocalDateTime deletedAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {

  public static final int MAX_IMAGE_COUNT = 6;

  public OfficialNotice {
    imageUrls = imageUrls == null ? List.of() : List.copyOf(imageUrls);
  }

  public static OfficialNotice create(
      String title, String content, AlarmLinkType linkType, String link, List<String> imageUrls) {
    validate(linkType, link, imageUrls);
    return new OfficialNotice(
        null, title, content, linkType, normalizeLink(linkType, link), imageUrls, null, null, null);
  }

  /** 본문과 이미지를 바꾼다. 빠진 이미지의 S3 파일은 지우지 않는다. */
  public OfficialNotice update(
      String newTitle,
      String newContent,
      AlarmLinkType newLinkType,
      String newLink,
      List<String> newImageUrls,
      LocalDateTime now) {
    validate(newLinkType, newLink, newImageUrls);
    return new OfficialNotice(
        id,
        newTitle,
        newContent,
        newLinkType,
        normalizeLink(newLinkType, newLink),
        newImageUrls,
        deletedAt,
        createdAt,
        now);
  }

  public OfficialNotice delete(LocalDateTime now) {
    return new OfficialNotice(
        id, title, content, linkType, linkPath, imageUrls, now, createdAt, updatedAt);
  }

  public boolean isDeleted() {
    return Objects.nonNull(deletedAt);
  }

  private static String normalizeLink(AlarmLinkType linkType, String link) {
    return AlarmLinkType.NONE.equals(linkType) ? null : link;
  }

  private static void validate(AlarmLinkType linkType, String link, List<String> imageUrls) {
    if (Objects.isNull(linkType)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_LINK);
    }
    boolean hasLink = Objects.nonNull(link) && !link.isBlank();
    if (!AlarmLinkType.NONE.equals(linkType) && !hasLink) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_LINK);
    }
    if (Objects.isNull(imageUrls)) {
      return;
    }
    if (imageUrls.size() > MAX_IMAGE_COUNT) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    }
    if (imageUrls.stream().anyMatch(Objects::isNull)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    }
  }
}
