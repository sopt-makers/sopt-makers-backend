package org.sopt.makers.api.controller.playground.coffeechat;

import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.GET_COFFEE_CHAT_REVIEWS;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatReviewsV2Response;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/members/coffeechat")
public class CoffeeChatV2Controller implements CoffeeChatV2Api {

  private final CoffeeChatV2Service coffeeChatV2Service;

  @Override
  @GetMapping("/reviews")
  public ResponseEntity<BaseResponse<?>> getRecentReviews() {
    return ResponseFactory.success(
        GET_COFFEE_CHAT_REVIEWS,
        CoffeeChatReviewsV2Response.from(coffeeChatV2Service.getRecentReviews()));
  }
}
