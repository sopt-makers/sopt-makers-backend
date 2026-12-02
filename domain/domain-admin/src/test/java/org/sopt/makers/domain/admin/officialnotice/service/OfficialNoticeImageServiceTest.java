package org.sopt.makers.domain.admin.officialnotice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeImageStoragePort;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeImageStoragePort.UploadUrl;

class OfficialNoticeImageServiceTest {

  private static final String PREFIX =
      "https://s3.ap-northeast-2.amazonaws.com/bucket/dev/notice-images/";
  private static final String PNG = PREFIX + "0f8fad5b-d9cb-469f-a165-70867728950e.png";
  private static final String JPG = PREFIX + "7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg";

  private final OfficialNoticeImageStoragePort storage = mock(OfficialNoticeImageStoragePort.class);
  private final OfficialNoticeImageService service = new OfficialNoticeImageService(storage);

  @BeforeEach
  void setUp() {
    when(storage.imageUrlPrefix()).thenReturn(PREFIX);
    when(storage.findSize(anyString())).thenReturn(OptionalLong.of(1000));
  }

  @Test
  @DisplayName("발급 형식이고 올라가 있는 1MB 이하 이미지는 통과한다")
  void acceptsIssuedImages() {
    when(storage.findSize(JPG))
        .thenReturn(OptionalLong.of(OfficialNoticeImageService.MAX_IMAGE_BYTES));

    assertThatCode(() -> service.validate(List.of(PNG, JPG), Set.of())).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("발급 형식이 아닌 주소는 거절한다")
  void rejectsNotIssuedUrls() {
    List<String> invalidUrls =
        List.of(
            PREFIX + "../banners/0f8fad5b-d9cb-469f-a165-70867728950e.png",
            PREFIX + "0f8fad5b-d9cb-469f-a165-70867728950e.gif",
            PREFIX + "image.png",
            "https://other.example.com/notice-images/0f8fad5b-d9cb-469f-a165-70867728950e.png");

    for (String url : invalidUrls) {
      assertThatThrownBy(() -> service.validate(List.of(url), Set.of()))
          .as(url)
          .isInstanceOf(OfficialNoticeException.class);
    }
  }

  @Test
  @DisplayName("6장을 넘으면 S3를 부르지 않고 거절한다")
  void rejectsTooManyImagesBeforeS3() {
    List<String> sevenUrls =
        java.util.stream.IntStream.range(0, 7)
            .mapToObj(i -> PREFIX + "0f8fad5b-d9cb-469f-a165-70867728950" + i + ".png")
            .toList();

    assertThatThrownBy(() -> service.validate(sevenUrls, Set.of()))
        .isInstanceOf(OfficialNoticeException.class)
        .extracting("error")
        .isEqualTo(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_COUNT);
    verify(storage, never()).findSize(anyString());
  }

  @Test
  @DisplayName("같은 주소를 두 번 넣으면 거절한다")
  void rejectsDuplicates() {
    assertThatThrownBy(() -> service.validate(List.of(PNG, PNG), Set.of()))
        .isInstanceOf(OfficialNoticeException.class);
  }

  @Test
  @DisplayName("올라가 있지 않은 이미지는 거절한다")
  void rejectsMissingObject() {
    when(storage.findSize(PNG)).thenReturn(OptionalLong.empty());

    assertThatThrownBy(() -> service.validate(List.of(PNG), Set.of()))
        .isInstanceOf(OfficialNoticeException.class)
        .extracting("error")
        .isEqualTo(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_URL);
  }

  @Test
  @DisplayName("1MB를 넘는 이미지는 거절한다")
  void rejectsLargeImage() {
    when(storage.findSize(PNG))
        .thenReturn(OptionalLong.of(OfficialNoticeImageService.MAX_IMAGE_BYTES + 1));

    assertThatThrownBy(() -> service.validate(List.of(PNG), Set.of()))
        .isInstanceOf(OfficialNoticeException.class)
        .extracting("error")
        .isEqualTo(OfficialNoticeFailure.INVALID_NOTICE_IMAGE_SIZE);
  }

  @Test
  @DisplayName("이미 공지에 붙어 있던 주소는 다시 검사하지 않는다(레거시에서 옮긴 이미지)")
  void skipsAttachedImages() {
    String legacy = "https://makers-banner.s3.ap-northeast-2.amazonaws.com/notice-images/a.png";

    assertThatCode(() -> service.validate(List.of(legacy, PNG), Set.of(legacy)))
        .doesNotThrowAnyException();
    verify(storage, never()).findSize(legacy);
  }

  @Test
  @DisplayName("업로드 URL은 UUID 파일 이름으로 발급하고, 지원하지 않는 형식은 거절한다")
  void createsUploadUrls() {
    when(storage.createUploadUrl(anyString(), eq("image/png")))
        .thenAnswer(inv -> new UploadUrl("signed", PREFIX + inv.getArgument(0)));

    var urls = service.createUploadUrls(List.of("image/png"));

    assertThat(urls)
        .singleElement()
        .satisfies(
            url -> {
              assertThat(url.uploadUrl()).isEqualTo("signed");
              assertThat(url.contentType()).isEqualTo("image/png");
              assertThatCode(() -> service.validate(List.of(url.imageUrl()), Set.of()))
                  .doesNotThrowAnyException();
            });
    assertThatThrownBy(() -> service.createUploadUrls(List.of("image/gif")))
        .isInstanceOf(OfficialNoticeException.class);
    verify(storage, never()).createUploadUrl(any(), eq("image/gif"));
  }
}
