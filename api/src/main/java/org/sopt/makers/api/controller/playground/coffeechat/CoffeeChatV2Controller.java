package org.sopt.makers.api.controller.playground.coffeechat;

import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.CREATE_COFFEE_CHAT_DETAILS;
import static org.sopt.makers.api.controller.playground.coffeechat.CoffeeChatSuccessCode.UPDATE_COFFEE_CHAT_DETAILS;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatDetailsV2Request;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/members/coffeechat")
public class CoffeeChatV2Controller implements CoffeeChatV2Api {

  private final CoffeeChatV2Service coffeeChatV2Service;

  @Override
  @PostMapping("/details")
  public ResponseEntity<BaseResponse<?>> createCoffeeChatDetails(
      @CurrentUserId Long userId, @Valid @RequestBody CoffeeChatDetailsV2Request request) {
    coffeeChatV2Service.createCoffeeChatDetails(
        userId,
        request.memberInfo().career(),
        request.memberInfo().introduction(),
        toCareerInfoList(request),
        request.coffeeChatInfo().sections(),
        request.coffeeChatInfo().bio(),
        request.coffeeChatInfo().topicTypes(),
        request.coffeeChatInfo().topic(),
        request.coffeeChatInfo().meetingType(),
        request.coffeeChatInfo().guideline());
    return ResponseFactory.success(CREATE_COFFEE_CHAT_DETAILS);
  }

  @Override
  @PutMapping("/details")
  public ResponseEntity<BaseResponse<?>> updateCoffeeChatDetails(
      @CurrentUserId Long userId, @Valid @RequestBody CoffeeChatDetailsV2Request request) {
    coffeeChatV2Service.updateCoffeeChatDetails(
        userId,
        request.memberInfo().career(),
        request.memberInfo().introduction(),
        toCareerInfoList(request),
        request.coffeeChatInfo().sections(),
        request.coffeeChatInfo().bio(),
        request.coffeeChatInfo().topicTypes(),
        request.coffeeChatInfo().topic(),
        request.coffeeChatInfo().meetingType(),
        request.coffeeChatInfo().guideline());
    return ResponseFactory.success(UPDATE_COFFEE_CHAT_DETAILS);
  }

  private List<CareerInfo> toCareerInfoList(CoffeeChatDetailsV2Request request) {
    List<CoffeeChatDetailsV2Request.CareerItem> items = request.memberInfo().careers();
    if (items == null) {
      return List.of();
    }
    return items.stream()
        .map(
            c ->
                new CareerInfo(
                    c.companyName(), c.title(), c.isCurrent(), c.startDate(), c.endDate()))
        .toList();
  }
}
