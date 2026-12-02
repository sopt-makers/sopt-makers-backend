package org.sopt.makers.domain.admin.officialnotice.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeImageStoragePort;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeImageStoragePort.UploadUrl;
import org.springframework.stereotype.Component;

/**
 * 공지 이미지. 업로드 URL을 발급하고, 공지에 붙일 이미지 주소를 검사한다. 공지를 수정·삭제해도 S3 파일은 지우지 않는다.
 *
 * <p>용량(1장당 1MB)은 저장할 때 S3에서 실제 크기를 확인한다. presigned PUT URL로는 업로드 크기를 막을 수 없고, 업로드 URL 요청 형식을 레거시와
 * 같게 두기 위해서다.
 */
@Component
@RequiredArgsConstructor
public class OfficialNoticeImageService {

  public static final long MAX_IMAGE_BYTES = 1024L * 1024L;

  /** {@link #createUploadUrls}가 만드는 파일 이름: UUID + 확장자. */
  private static final String ISSUED_FILE_NAME =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(png|jpg|webp)";

  private static final Map<String, String> EXTENSIONS =
      Map.of("image/png", "png", "image/jpeg", "jpg", "image/webp", "webp");

  private final OfficialNoticeImageStoragePort noticeImageStoragePort;

  public List<IssuedUploadUrl> createUploadUrls(List<String> contentTypes) {
    return contentTypes.stream().map(this::createUploadUrl).toList();
  }

  /**
   * 공지에 붙일 이미지 주소를 검사한다. 같은 주소를 두 번 넣으면 거절한다.
   *
   * <p>이미 공지에 붙어 있던 주소는 다시 검사하지 않는다. 레거시에서 옮겨 온 공지는 레거시 버킷 주소를 그대로 쓰기 때문이다. 새로 붙이는 주소는 발급
   * 형식(notice-images/&lt;uuid&gt;.&lt;확장자&gt;)이어야 하고, 실제로 올라가 있어야 하며, 1MB 이하여야 한다.
   */
  public void validate(List<String> imageUrls, Collection<String> attachedImageUrls) {
    if (Objects.isNull(imageUrls) || imageUrls.isEmpty()) {
      return;
    }
    // 장수는 S3를 부르기 전에 본다.
    if (imageUrls.size() > OfficialNotice.MAX_IMAGE_COUNT) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    }
    if (imageUrls.stream().anyMatch(Objects::isNull)
        || new HashSet<>(imageUrls).size() != imageUrls.size()) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    }
    Pattern issuedUrl =
        Pattern.compile(Pattern.quote(noticeImageStoragePort.imageUrlPrefix()) + ISSUED_FILE_NAME);
    imageUrls.stream()
        .filter(url -> !attachedImageUrls.contains(url))
        .forEach(url -> validateNewImage(url, issuedUrl));
  }

  private void validateNewImage(String url, Pattern issuedUrl) {
    if (!issuedUrl.matcher(url).matches()) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    }
    OptionalLong size = noticeImageStoragePort.findSize(url);
    if (size.isEmpty()) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
    }
    if (size.getAsLong() > MAX_IMAGE_BYTES) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_SIZE);
    }
  }

  private IssuedUploadUrl createUploadUrl(String contentType) {
    String extension = Objects.isNull(contentType) ? null : EXTENSIONS.get(contentType);
    if (Objects.isNull(extension)) {
      throw new OfficialNoticeException(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_TYPE);
    }
    UploadUrl uploadUrl =
        noticeImageStoragePort.createUploadUrl(UUID.randomUUID() + "." + extension, contentType);
    return new IssuedUploadUrl(uploadUrl.uploadUrl(), uploadUrl.imageUrl(), contentType);
  }

  public record IssuedUploadUrl(String uploadUrl, String imageUrl, String contentType) {}
}
