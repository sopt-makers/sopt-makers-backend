package org.sopt.makers.api.controller.playground.coffeechat.dto;

import java.util.List;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service.ReviewResult;

public record CoffeeChatReviewsV2Response(List<ReviewResponse> coffeeChatReviewList) {

  public static CoffeeChatReviewsV2Response from(List<ReviewResult> results) {
    return new CoffeeChatReviewsV2Response(results.stream().map(ReviewResponse::from).toList());
  }

  public record ReviewResponse(
      Long reviewId,
      String profileImage,
      String nickname,
      String part,
      List<String> soptActivities,
      String content,
      List<String> topicTypeList) {

    private static ReviewResponse from(ReviewResult result) {
      return new ReviewResponse(
          result.reviewId(),
          result.profileImage(),
          result.nickname(),
          result.part(),
          result.soptActivities(),
          result.content(),
          result.topicTypeList());
    }
  }
}
