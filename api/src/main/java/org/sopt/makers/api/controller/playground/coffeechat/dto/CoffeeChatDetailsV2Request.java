package org.sopt.makers.api.controller.playground.coffeechat.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.sopt.makers.domain.playground.coffeechat.enums.Career;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatSection;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.enums.MeetingType;

public record CoffeeChatDetailsV2Request(
    @NotNull @Valid MemberInfoRequest memberInfo, @NotNull @Valid CoffeeChatInfo coffeeChatInfo) {

  public record MemberInfoRequest(
      Career career, String introduction, List<@Valid CareerItem> careers) {}

  public record CareerItem(
      @NotBlank String companyName,
      @NotBlank String title,
      @NotNull Boolean isCurrent,
      @Pattern(regexp = "\\d{4}-\\d{2}") String startDate,
      @Pattern(regexp = "\\d{4}-\\d{2}") String endDate) {}

  public record CoffeeChatInfo(
      List<CoffeeChatSection> sections,
      String bio,
      List<CoffeeChatTopicType> topicTypes,
      String topic,
      MeetingType meetingType,
      String guideline) {}
}
