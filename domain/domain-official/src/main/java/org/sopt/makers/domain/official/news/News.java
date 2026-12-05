package org.sopt.makers.domain.official.news;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

public record News(
    Integer id,
    String imageUrl,
    String title,
    String link,
    Instant publishedAt,
    boolean hidden,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    NewsType type,
    String instagramPostId) {
  public News(
      Integer id,
      String imageUrl,
      String title,
      String link,
      Instant publishedAt,
      boolean hidden,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    this(
        id,
        imageUrl,
        title,
        link,
        publishedAt,
        hidden,
        createdAt,
        updatedAt,
        NewsType.fromLink(link),
        null);
  }

  public static News fromInstagramPost(
      String title, String link, String imageUrl, String postId, Instant publishedAt) {
    return new News(
        null, imageUrl, title, link, publishedAt, false, null, null, NewsType.INSTAGRAM, postId);
  }

  public String publishedDate() {
    return publishedAt == null
        ? null
        : publishedAt
            .atZone(ZoneId.of("Asia/Seoul"))
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd"));
  }

  public static News create(String imageUrl, String title, String link) {
    return create(imageUrl, title, link, null);
  }

  public static News create(String imageUrl, String title, String link, NewsType type) {
    return new News(
        null,
        imageUrl,
        title,
        link,
        null,
        false,
        null,
        null,
        type != null ? type : NewsType.fromLink(link),
        null);
  }

  public News update(String imageUrl, String title, String link) {
    return update(imageUrl, title, link, null);
  }

  public News update(String imageUrl, String title, String link, NewsType type) {
    NewsType resolved =
        instagramPostId != null
            ? NewsType.INSTAGRAM
            : type != null
                ? type
                : java.util.Objects.equals(this.link, link) ? this.type : NewsType.fromLink(link);
    return new News(
        id,
        imageUrl,
        title,
        link,
        publishedAt,
        hidden,
        createdAt,
        updatedAt,
        resolved,
        instagramPostId);
  }
}
