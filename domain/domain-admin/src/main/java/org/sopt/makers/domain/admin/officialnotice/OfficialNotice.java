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
 * @param createdBy 작성한 관리자 id(admin.admin_id). 작성자를 기록하기 전에 만든 공지는 null
 * @param updatedBy 마지막으로 수정한 관리자 id(발송 전 공지의 일시만 바꾼 경우 포함). 작성 때는 작성자와 같다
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
    LocalDateTime updatedAt,
    Long createdBy,
    Long updatedBy) {

  public static final int MAX_IMAGE_COUNT = 6;

  /** 제목 최대 길이(코드포인트). 어드민 디자인의 입력 제한과 같다. DB 한도(255)와는 별개다. */
  public static final int MAX_TITLE_LENGTH = 20;

  public OfficialNotice {
    imageUrls = imageUrls == null ? List.of() : List.copyOf(imageUrls);
  }

  public static OfficialNotice create(
      String title,
      String content,
      AlarmLinkType linkType,
      String link,
      List<String> imageUrls,
      Long adminId) {
    validateTitle(title);
    validate(linkType, link, imageUrls);
    return new OfficialNotice(
        null,
        title,
        content,
        linkType,
        normalizeLink(linkType, link),
        imageUrls,
        null,
        null,
        null,
        adminId,
        adminId);
  }

  /**
   * 본문과 이미지를 바꾼다. 빠진 이미지의 S3 파일은 지우지 않는다.
   *
   * <p>제목 길이는 제목이 바뀐 경우에만 본다. 20자 제한 전에 만든 긴 제목의 공지도 본문은 고칠 수 있어야 한다.
   */
  public OfficialNotice update(
      String newTitle,
      String newContent,
      AlarmLinkType newLinkType,
      String newLink,
      List<String> newImageUrls,
      Long adminId,
      LocalDateTime now) {
    if (!Objects.equals(title, newTitle)) {
      validateTitle(newTitle);
    }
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
        now,
        createdBy,
        adminId);
  }

  /**
   * 요청 내용이 지금 공지와 같은지. 같으면 수정하지 않는다(저장만 눌러도 수정 시각·수정자가 바뀌어 "수정됨"이 되지 않게). 링크 없음(NONE)의 주소와 이미지
   * null은 저장할 때와 같은 기준으로 맞춰 비교한다.
   */
  public boolean hasSameContent(
      String otherTitle,
      String otherContent,
      AlarmLinkType otherLinkType,
      String otherLink,
      List<String> otherImageUrls) {
    List<String> normalizedImageUrls = Objects.isNull(otherImageUrls) ? List.of() : otherImageUrls;
    return Objects.equals(title, otherTitle)
        && Objects.equals(content, otherContent)
        && linkType == otherLinkType
        && Objects.equals(linkPath, normalizeLink(otherLinkType, otherLink))
        && imageUrls.equals(normalizedImageUrls);
  }

  public OfficialNotice delete(LocalDateTime now) {
    return new OfficialNotice(
        id, title, content, linkType, linkPath, imageUrls, now, createdAt, updatedAt, createdBy,
        updatedBy);
  }

  public boolean isDeleted() {
    return Objects.nonNull(deletedAt);
  }

  private static String normalizeLink(AlarmLinkType linkType, String link) {
    return AlarmLinkType.NONE.equals(linkType) ? null : link;
  }

  /** 이모지처럼 두 char로 된 문자도 한 자로 세도록 코드포인트로 센다. */
  private static void validateTitle(String title) {
    if (Objects.isNull(title) || title.codePointCount(0, title.length()) > MAX_TITLE_LENGTH) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_TITLE_LENGTH);
    }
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
