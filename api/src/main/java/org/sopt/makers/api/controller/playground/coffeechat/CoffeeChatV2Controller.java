package org.sopt.makers.api.controller.playground.coffeechat;

import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.GET_COFFEE_CHATS;
import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.GET_COFFEE_CHAT_DETAIL;
import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.GET_COFFEE_CHAT_REVIEWS;
import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.SEND_COFFEE_CHAT_REQUEST;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatReviewsV2Response;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatSummaryV2Response;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatV2Request;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatsV2Response;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<?>> getCoffeeChats(
      @CurrentUserId Long userId,
      @RequestParam(required = false) String section,
      @RequestParam(required = false) String topicType,
      @RequestParam(required = false) String career,
      @RequestParam(required = false) String part,
      @RequestParam(required = false) String search) {
    return ResponseFactory.success(
        GET_COFFEE_CHATS,
        CoffeeChatsV2Response.from(
            coffeeChatV2Service.getCoffeeChats(userId, section, topicType, career, part, search)));
  }

  @Override
  @GetMapping("/{memberId}")
  public ResponseEntity<BaseResponse<?>> getCoffeeChatSummary(
      @CurrentUserId Long userId, @PathVariable Long memberId) {
    return ResponseFactory.success(
        GET_COFFEE_CHAT_DETAIL,
        CoffeeChatSummaryV2Response.from(
            coffeeChatV2Service.getCoffeeChatSummary(userId, memberId)));
  }

  @Override
  @PostMapping
  public ResponseEntity<BaseResponse<?>> sendCoffeeChatRequest(
      @CurrentUserId Long userId, @Valid @RequestBody CoffeeChatV2Request request) {
    coffeeChatV2Service.sendCoffeeChatRequest(
        userId,
        request.receiverId(),
        request.senderPhone(),
        request.chipCodeList(),
        request.content());
    return ResponseFactory.success(SEND_COFFEE_CHAT_REQUEST);
  }
}
