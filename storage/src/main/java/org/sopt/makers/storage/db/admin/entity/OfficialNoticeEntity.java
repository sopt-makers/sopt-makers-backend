package org.sopt.makers.storage.db.admin.entity;

import static lombok.AccessLevel.PROTECTED;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ListIndexBase;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * 임원진 공식 공지. 레거시 operation의 notices·notice_images와 같은 구조다(이관 때 ID를 보존해 옮긴다).
 *
 * <p>이미지만 바뀌면 Hibernate가 공지 행을 UPDATE하지 않아 {@code @LastModifiedDate}가 갱신되지 않는다. 그래서 {@link
 * #apply}에서 updated_at을 직접 넣는다.
 */
@Getter
@Entity
@Table(name = "official_notices")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = PROTECTED)
public class OfficialNoticeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "title", nullable = false)
  private String title;

  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  private String content;

  @Enumerated(EnumType.STRING)
  @Column(name = "link_type", nullable = false)
  private AlarmLinkType linkType;

  @Column(name = "link_path", columnDefinition = "TEXT")
  private String linkPath;

  /**
   * 보여줄 순서대로. display_order는 1부터 저장한다(레거시·이관도 같은 기준).
   *
   * <p>목록 조회는 공지 여러 건의 이미지를 IN 쿼리 한 번으로 읽는다(공지마다 한 번씩 읽지 않게).
   */
  @ElementCollection
  @BatchSize(size = 100)
  @CollectionTable(name = "official_notice_images", joinColumns = @JoinColumn(name = "notice_id"))
  @OrderColumn(name = "display_order", nullable = false)
  @ListIndexBase(1)
  private List<OfficialNoticeImageEmbeddable> images = new ArrayList<>();

  @Column(name = "deleted_at")
  private LocalDateTime deletedAt;

  /** 작성한 관리자 id(admin.admin_id). 작성자를 기록하기 전에 만든 공지는 null. FK는 없다(V7 주석). */
  @Column(name = "created_by", updatable = false)
  private Long createdBy;

  /** 마지막으로 수정한 관리자 id(발송 전 공지의 일시만 바꾼 경우 포함). 작성 때는 작성자와 같다. */
  @Column(name = "updated_by")
  private Long updatedBy;

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  public static OfficialNoticeEntity from(OfficialNotice notice) {
    OfficialNoticeEntity entity = new OfficialNoticeEntity();
    entity.createdBy = notice.createdBy();
    entity.apply(notice);
    return entity;
  }

  /** 도메인 모델의 변경을 반영한다. ID와 생성 시각은 바꾸지 않는다. */
  public void apply(OfficialNotice notice) {
    this.title = notice.title();
    this.content = notice.content();
    this.linkType = notice.linkType();
    this.linkPath = notice.linkPath();
    this.deletedAt = notice.deletedAt();
    this.updatedBy = notice.updatedBy();
    if (Objects.nonNull(notice.updatedAt())) {
      this.updatedAt = notice.updatedAt();
    }
    List<String> currentUrls = images.stream().map(OfficialNoticeImageEmbeddable::getUrl).toList();
    if (!currentUrls.equals(notice.imageUrls())) {
      images.clear();
      notice.imageUrls().forEach(url -> images.add(OfficialNoticeImageEmbeddable.of(url)));
    }
  }

  public OfficialNotice toDomain() {
    return new OfficialNotice(
        id,
        title,
        content,
        linkType,
        linkPath,
        images.stream().map(OfficialNoticeImageEmbeddable::getUrl).toList(),
        deletedAt,
        createdAt,
        updatedAt,
        createdBy,
        updatedBy);
  }
}
