package org.sopt.makers.api.controller.playground.coffeechat.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicChip;
import org.sopt.makers.domain.playground.coffeechat.service.CoffeeChatV2Service.SummaryResult;

public record CoffeeChatSummaryV2Response(
    Long memberId,
    String bio,
    String profileImage,
    String name,
    String career,
    String organization,
    String companyJob,
    String introduction,
    List<String> sections,
    List<String> topicTypeList,
    String topic,
    String meetingType,
    String guideline,
    boolean isMine,
    boolean isBlind,
    List<TopicChipsResponse> topicChipList) {

  public static CoffeeChatSummaryV2Response from(SummaryResult result) {
    return new CoffeeChatSummaryV2Response(
        result.memberId(),
        result.bio(),
        result.profileImage(),
        result.name(),
        result.career(),
        result.organization(),
        result.companyJob(),
        result.introduction(),
        result.sections(),
        result.topicTypeList(),
        result.topic(),
        result.meetingType(),
        result.guideline(),
        result.isMine(),
        result.isBlind(),
        TopicChipsResponse.listFrom(result.topicChips()));
  }

  public record TopicChipsResponse(String topicType, List<ChipResponse> chipList) {

    private static List<TopicChipsResponse> listFrom(List<CoffeeChatTopicChip> chips) {
      return chips.stream()
          .collect(
              Collectors.groupingBy(
                  CoffeeChatTopicChip::getTopicType,
                  LinkedHashMap::new,
                  Collectors.mapping(ChipResponse::from, Collectors.toList())))
          .entrySet()
          .stream()
          .map(entry -> new TopicChipsResponse(entry.getKey().getTitle(), entry.getValue()))
          .toList();
    }
  }

  public record ChipResponse(String code, String label) {

    private static ChipResponse from(CoffeeChatTopicChip chip) {
      return new ChipResponse(chip.name(), chip.getLabel());
    }
  }
}
