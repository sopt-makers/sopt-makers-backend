package org.sopt.makers.api.controller.official.news.dto;

import java.util.List;
import org.sopt.makers.domain.official.news.News;
import org.sopt.makers.domain.official.news.NewsType;

public record NewsResponse(
    Integer id, String image, String title, String link, NewsType type, String instagramPostId) {

  public static NewsResponse of(News news) {
    return new NewsResponse(
        news.id(), news.imageUrl(), news.title(), news.link(), news.type(), news.instagramPostId());
  }

  public static List<NewsResponse> of(List<News> news) {
    return news.stream().map(NewsResponse::of).toList();
  }
}
