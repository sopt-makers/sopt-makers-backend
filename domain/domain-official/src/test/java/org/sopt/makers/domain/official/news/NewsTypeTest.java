package org.sopt.makers.domain.official.news;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NewsTypeTest {
  @Test
  @DisplayName("모든 생성 경로에서 타입 생략 시 링크로 출처를 추론하고 명시한 타입은 유지한다")
  void resolvesTypeAcrossCreationPaths() {
    String link = "https://blog.naver.com/sopt";
    for (NewsType type : new NewsType[] {null, NewsType.OTHER}) {
      NewsType expected = type == null ? NewsType.BLOG : type;
      assertThat(News.create("image", "title", link, type).type()).isEqualTo(expected);
      assertThat(News.builder().link(link).type(type).build().type()).isEqualTo(expected);
      assertThat(new News(null, "image", "title", link, null, false, null, null, type, null).type())
          .isEqualTo(expected);
    }
    assertThat(News.builder().build().type()).isEqualTo(NewsType.OTHER);
    assertThat(News.create("image", "title", link).toBuilder().type(null).build().type())
        .isEqualTo(NewsType.BLOG);
  }

  @Test
  @DisplayName("알려진 호스트로 출처를 분류하고 유사 도메인과 잘못된 링크는 OTHER로 처리한다")
  void infersKnownHostsAndRejectsLookalikes() {
    for (String link :
        new String[] {
          "https://blog.naver.com/sopt", "//team.tistory.com/post", "https://velog.io/@sopt"
        }) assertThat(NewsType.fromLink(link)).isEqualTo(NewsType.BLOG);
    assertThat(NewsType.fromLink("http://WWW.INSTAGRAM.COM/p/1")).isEqualTo(NewsType.INSTAGRAM);
    for (String link :
        new String[] {
          "https://instagram.com.evil.com/p/1", "https://evil.com/blog.naver.com", "invalid", ""
        }) assertThat(NewsType.fromLink(link)).isEqualTo(NewsType.OTHER);
    assertThat(NewsType.fromLink(null)).isEqualTo(NewsType.OTHER);
  }

  @Test
  @DisplayName("타입 생략 시 기존 출처를 유지하고 링크나 명시한 타입이 바뀌면 출처를 갱신한다")
  void preservesExplicitTypeUntilLinkChanges() {
    News news = News.create("image", "title", "https://custom.example/post", NewsType.BLOG);
    assertThat(news.update("image", "edited", news.link()).type()).isEqualTo(NewsType.BLOG);
    assertThat(news.update("image", "edited", "https://instagram.com/p/1").type())
        .isEqualTo(NewsType.INSTAGRAM);
    assertThat(news.update("image", "edited", news.link(), NewsType.OTHER).type())
        .isEqualTo(NewsType.OTHER);
  }

  @Test
  @DisplayName("인스타 수집 소식은 수정해도 INSTAGRAM 출처와 게시물 ID를 유지한다")
  void collectedNewsAlwaysKeepsInstagramType() {
    News news =
        News.fromInstagramPost("title", "https://example.com", "image", "post-id", Instant.now());
    assertThat(news.type()).isEqualTo(NewsType.INSTAGRAM);
    assertThat(news.update("image", "edited", news.link(), NewsType.BLOG).type())
        .isEqualTo(NewsType.INSTAGRAM);
    assertThat(news.update("image", "edited", news.link()).instagramPostId()).isEqualTo("post-id");
  }
}
