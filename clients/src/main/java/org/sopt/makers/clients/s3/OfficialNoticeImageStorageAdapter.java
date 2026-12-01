package org.sopt.makers.clients.s3;

import java.net.URI;
import java.time.Duration;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sopt.makers.clients.s3.exception.S3Exception;
import org.sopt.makers.clients.s3.exception.S3Failure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeImageStoragePort;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * 공지 이미지 저장소. 공용 버킷의 {@code <baseDir>notice-images/} 아래에 둔다. DB에는 S3 절대 URL을 저장하고, 공지를 수정·삭제해도 파일은
 * 지우지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfficialNoticeImageStorageAdapter implements OfficialNoticeImageStoragePort {

  static final String IMAGE_DIRECTORY = "notice-images/";

  /** 레거시 공지 업로드 URL과 같은 유효 시간. */
  private static final Duration UPLOAD_URL_EXPIRATION = Duration.ofMinutes(20);

  private static final int NOT_FOUND = 404;

  private final S3Presigner s3Presigner;
  private final S3Client s3Client;
  private final S3Property property;

  @Override
  public UploadUrl createUploadUrl(String fileName, String contentType) {
    String key = imageKeyPrefix() + fileName;
    PutObjectPresignRequest presignRequest =
        PutObjectPresignRequest.builder()
            .signatureDuration(UPLOAD_URL_EXPIRATION)
            .putObjectRequest(
                PutObjectRequest.builder()
                    .bucket(property.bucket())
                    .key(key)
                    .contentType(contentType)
                    .build())
            .build();
    String uploadUrl = s3Presigner.presignPutObject(presignRequest).url().toString();
    return new UploadUrl(uploadUrl, toUrl(key));
  }

  @Override
  public String imageUrlPrefix() {
    return toUrl(imageKeyPrefix());
  }

  @Override
  public OptionalLong findSize(String imageUrl) {
    String key = toKey(imageUrl);
    try {
      Long size =
          s3Client
              .headObject(HeadObjectRequest.builder().bucket(property.bucket()).key(key).build())
              .contentLength();
      return size == null ? OptionalLong.empty() : OptionalLong.of(size);
    } catch (software.amazon.awssdk.services.s3.model.S3Exception e) {
      if (e.statusCode() == NOT_FOUND) {
        return OptionalLong.empty();
      }
      log.error("공지 이미지 크기 확인 실패 - key={}", key, e);
      throw new S3Exception(S3Failure.FILE_READ_FAILED);
    }
  }

  private String imageKeyPrefix() {
    String baseDir = property.baseDir();
    if (!baseDir.isEmpty() && !baseDir.endsWith("/")) {
      baseDir = baseDir + "/";
    }
    return baseDir + IMAGE_DIRECTORY;
  }

  private String toUrl(String key) {
    return String.format(
        "https://s3.%s.amazonaws.com/%s/%s", property.region(), property.bucket(), key);
  }

  /** {@link #toUrl}의 반대. 호출하는 쪽이 {@link #imageUrlPrefix()}로 시작하는 주소만 넘긴다. */
  private String toKey(String imageUrl) {
    String path = URI.create(imageUrl).getPath();
    String bucketPath = "/" + property.bucket() + "/";
    if (path == null || !path.startsWith(bucketPath)) {
      throw new S3Exception(S3Failure.INVALID_FILE_URL);
    }
    return path.substring(bucketPath.length());
  }
}
