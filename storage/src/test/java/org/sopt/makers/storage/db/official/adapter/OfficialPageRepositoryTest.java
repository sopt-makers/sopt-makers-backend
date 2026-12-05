package org.sopt.makers.storage.db.official.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.official.faq.*;
import org.sopt.makers.domain.official.faq.service.FaqService;
import org.sopt.makers.domain.official.homepage.review.*;
import org.sopt.makers.domain.official.news.News;
import org.sopt.makers.storage.db.official.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.auto_quote_keyword=true")
@ContextConfiguration(classes = OfficialPageRepositoryTest.Config.class)
@Import({FaqRepositoryAdapter.class, HomepageReviewRepositoryAdapter.class})
class OfficialPageRepositoryTest {
  @Autowired private TestEntityManager em;
  @Autowired private FaqRepositoryAdapter faqs;
  @Autowired private HomepageReviewRepositoryAdapter reviews;

  @Test
  @DisplayName("소식의 출처 타입과 인스타 게시물 ID를 저장하고 조회한다")
  void persistsNewsTypeAndInstagramPostId() {
    var entity =
        em.persistAndFlush(
            NewsEntity.fromDomain(
                News.fromInstagramPost(
                    "소식", "https://example.com", "image", "post-id", Instant.now())));
    em.clear();
    var news = em.find(NewsEntity.class, entity.getId()).toDomain();
    assertThat(news.type()).isEqualTo(org.sopt.makers.domain.official.news.NewsType.INSTAGRAM);
    assertThat(news.instagramPostId()).isEqualTo("post-id");
  }

  @Test
  @DisplayName("FAQ 전체 삭제 시 파트와 카테고리 FAQ를 모두 삭제한다")
  void deletesAllFaqs() {
    faqs.saveAll(
        List.of(
            new Faq(null, FaqCategory.WEB, List.of(new Faq.QuestionAnswer("질문", "답변"))),
            new Faq(null, FaqCategory.QUALIFICATION, List.of())));
    em.flush();
    em.clear();
    faqs.deleteAll();
    em.flush();
    em.clear();
    assertThat(faqs.findAll()).isEmpty();
  }

  @Test
  @DisplayName("후기 유형을 저장하고 조회한다")
  void persistsReviewType() {
    var entity =
        em.persistAndFlush(
            HomepageReviewEntity.fromDomain(
                new HomepageReview(
                    null, HomepageReviewType.RECRUITING, "후기", "내용", "작성자", null, null)));
    em.clear();
    assertThat(em.find(HomepageReviewEntity.class, entity.getId()).toDomain().type())
        .isEqualTo(HomepageReviewType.RECRUITING);
  }

  @Test
  @DisplayName("소식의 게시일과 숨김 여부를 저장하고 조회한다")
  void persistsNewsMetadata() {
    var time = Instant.parse("2026-01-01T16:00:00Z");
    var entity =
        em.persistAndFlush(
            NewsEntity.fromDomain(
                new News(
                    null,
                    "image",
                    "소식",
                    "link",
                    time,
                    true,
                    null,
                    null,
                    org.sopt.makers.domain.official.news.NewsType.fromLink("link"),
                    null)));
    em.clear();
    var news = em.find(NewsEntity.class, entity.getId()).toDomain();
    assertThat(news.publishedAt()).isEqualTo(time);
    assertThat(news.hidden()).isTrue();
    assertThat(news.publishedDate()).isEqualTo("2026.01.02");
  }

  @Test
  @DisplayName("후기 개수는 유형별로 구분하여 집계한다")
  void countsReviewsByType() {
    reviews.save(HomepageReview.create(HomepageReviewType.ACTIVITY, "활동1", "내용", "작성자"));
    reviews.save(HomepageReview.create(HomepageReviewType.ACTIVITY, "활동2", "내용", "작성자"));
    reviews.save(HomepageReview.create(HomepageReviewType.RECRUITING, "지원", "내용", "작성자"));
    em.flush();
    em.clear();
    assertThat(reviews.countByType(HomepageReviewType.ACTIVITY)).isEqualTo(2);
    assertThat(reviews.countByType(HomepageReviewType.RECRUITING)).isEqualTo(1);
    assertThat(reviews.findAllByOrderByIdAsc())
        .extracting(HomepageReview::type)
        .containsExactly(
            HomepageReviewType.ACTIVITY,
            HomepageReviewType.ACTIVITY,
            HomepageReviewType.RECRUITING);
  }

  @Test
  @DisplayName("전달한 FAQ 목록으로 DB의 전체 FAQ를 교체한다")
  void replacesCategoryFaqs() {
    faqs.saveAll(
        List.of(
            new Faq(null, FaqCategory.WEB, List.of()),
            new Faq(null, FaqCategory.ACTIVITY, List.of())));
    em.flush();
    em.clear();
    new FaqService(faqs)
        .bulkCreate(
            List.of(
                new FaqService.BulkCreateFaqData(
                    FaqCategory.QUALIFICATION,
                    List.of(new FaqService.BulkCreateFaqData.QuestionData("질문", "답변")))));
    em.flush();
    em.clear();
    assertThat(faqs.findAll()).extracting(Faq::category).containsExactly(FaqCategory.QUALIFICATION);
    assertThat(
            faqs.findAll().stream()
                .filter(f -> f.category() == FaqCategory.QUALIFICATION)
                .findFirst()
                .orElseThrow()
                .questions())
        .containsExactly(new Faq.QuestionAnswer("질문", "답변"));
  }

  @Test
  @DisplayName("게시일 없이 생성한 소식은 저장 시 게시일을 설정한다")
  void initializesNewsPublishedAt() {
    var before = Instant.now();
    var entity = em.persistAndFlush(NewsEntity.fromDomain(News.create("image", "소식", "link")));
    em.clear();
    assertThat(em.find(NewsEntity.class, entity.getId()).toDomain().publishedAt())
        .isBetween(before, Instant.now());
  }

  @Configuration
  @EntityScan(basePackages = "org.sopt.makers.storage.db.official.entity")
  @EnableJpaRepositories(basePackages = "org.sopt.makers.storage.db.official.repository")
  static class Config {}
}
