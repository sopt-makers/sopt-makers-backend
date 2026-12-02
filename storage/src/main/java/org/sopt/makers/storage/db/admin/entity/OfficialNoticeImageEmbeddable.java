package org.sopt.makers.storage.db.admin.entity;

import static lombok.AccessLevel.PROTECTED;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 공지 이미지. 공지에 딸린 값이라 별도 ID 없이 official_notice_images(notice_id, display_order)에 저장한다. */
@Getter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor(access = PROTECTED)
public class OfficialNoticeImageEmbeddable {

  @Column(name = "url", nullable = false, columnDefinition = "TEXT")
  private String url;

  static OfficialNoticeImageEmbeddable of(String url) {
    OfficialNoticeImageEmbeddable image = new OfficialNoticeImageEmbeddable();
    image.url = url;
    return image;
  }
}
