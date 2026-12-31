package org.sopt.makers.domain.playground.coffeechat.service;

import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.ALREADY_EXISTS_COFFEE_CHAT;
import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.COFFEE_CHAT_NOT_REGISTERED;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChat;
import org.sopt.makers.domain.playground.coffeechat.enums.Career;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatSection;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.enums.MeetingType;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatException;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatCareerPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatRepositoryPort;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CoffeeChatV2Service {

  private final CoffeeChatRepositoryPort coffeeChatRepositoryPort;
  private final CoffeeChatCareerPort coffeeChatCareerPort;

  @Transactional
  public void createCoffeeChatDetails(
      Long memberId,
      Career career,
      String introduction,
      List<CareerInfo> careers,
      List<CoffeeChatSection> sections,
      String bio,
      List<CoffeeChatTopicType> topicTypes,
      String topic,
      MeetingType meetingType,
      String guideline) {
    if (coffeeChatRepositoryPort.existsByMemberIdAndActive(memberId)) {
      throw new CoffeeChatException(ALREADY_EXISTS_COFFEE_CHAT);
    }
    coffeeChatRepositoryPort.save(
        new CoffeeChat(
            null,
            memberId,
            true,
            career,
            introduction,
            sections,
            bio,
            topicTypes,
            topic,
            meetingType,
            guideline,
            null,
            null));
    coffeeChatCareerPort.replaceAll(memberId, careers);
  }

  @Transactional
  public void updateCoffeeChatDetails(
      Long memberId,
      Career career,
      String introduction,
      List<CareerInfo> careers,
      List<CoffeeChatSection> sections,
      String bio,
      List<CoffeeChatTopicType> topicTypes,
      String topic,
      MeetingType meetingType,
      String guideline) {
    CoffeeChat coffeeChat =
        coffeeChatRepositoryPort
            .findByMemberId(memberId)
            .orElseThrow(() -> new CoffeeChatException(COFFEE_CHAT_NOT_REGISTERED));
    coffeeChatRepositoryPort.save(
        coffeeChat.withInfo(
            career, introduction, sections, bio, topicTypes, topic, meetingType, guideline));
    coffeeChatCareerPort.replaceAll(memberId, careers);
  }
}
