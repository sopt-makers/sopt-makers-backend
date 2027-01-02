package org.sopt.makers.api.controller.playground.coffeechat.dto;

import java.util.List;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service.CardResult;

public record CoffeeChatsV2Response(List<CardResponse> coffeeChatList) {

  public static CoffeeChatsV2Response from(List<CardResult> results) {
    return new CoffeeChatsV2Response(results.stream().map(CardResponse::from).toList());
  }

  public record CardResponse(
      Long memberId,
      String bio,
      List<String> topicTypeList,
      String profileImage,
      String name,
      String career,
      String organization,
      String companyJob,
      List<String> soptActivities,
      boolean isNew,
      boolean isMine,
      boolean isBlind) {

    private static CardResponse from(CardResult result) {
      return new CardResponse(
          result.memberId(),
          result.bio(),
          result.topicTypeList(),
          result.profileImage(),
          result.name(),
          result.career(),
          result.organization(),
          result.companyJob(),
          result.soptActivities(),
          result.isNew(),
          result.isMine(),
          result.isBlind());
    }
  }
}
