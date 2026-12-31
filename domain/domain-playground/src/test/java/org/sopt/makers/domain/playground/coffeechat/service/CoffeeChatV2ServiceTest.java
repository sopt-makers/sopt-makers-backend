package org.sopt.makers.domain.playground.coffeechat.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChat;
import org.sopt.makers.domain.playground.coffeechat.enums.Career;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatSection;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.enums.MeetingType;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatException;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatCareerPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatRepositoryPort;
import org.sopt.makers.domain.user.exception.UserException;
import org.sopt.makers.domain.user.exception.UserFailure;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;

class CoffeeChatV2ServiceTest {

  private static final Long MEMBER_ID = 1L;

  private final CoffeeChatRepositoryPort coffeeChatRepositoryPort =
      mock(CoffeeChatRepositoryPort.class);
  private final CoffeeChatCareerPort coffeeChatCareerPort = mock(CoffeeChatCareerPort.class);

  private final CoffeeChatV2Service service =
      new CoffeeChatV2Service(coffeeChatRepositoryPort, coffeeChatCareerPort);

  // --- fixtures ---

  private static final Career CAREER = Career.EMPLOYEE;
  private static final String INTRODUCTION = "안녕하세요";
  private static final List<CoffeeChatSection> SECTIONS = List.of(CoffeeChatSection.FRONTEND);
  private static final String BIO = "커리어 상담";
  private static final List<CoffeeChatTopicType> TOPIC_TYPES = List.of(CoffeeChatTopicType.CAREER);
  private static final String TOPIC = "주니어 커리어 상담";
  private static final MeetingType MEETING_TYPE = MeetingType.ONLINE;
  private static final String GUIDELINE = "질문 미리 준비해주세요";

  private static final List<CareerInfo> CAREERS =
      List.of(
          new CareerInfo("카카오", "프론트엔드 개발자", true, "2022-03", null),
          new CareerInfo("네이버", "프론트엔드 개발자", false, "2020-01", "2022-02"));

  private CoffeeChat existingCoffeeChat() {
    return new CoffeeChat(
        10L,
        MEMBER_ID,
        true,
        CAREER,
        INTRODUCTION,
        SECTIONS,
        BIO,
        TOPIC_TYPES,
        TOPIC,
        MEETING_TYPE,
        GUIDELINE,
        null,
        null);
  }

  // ======================================================
  // createCoffeeChatDetails
  // ======================================================

  @Nested
  @DisplayName("createCoffeeChatDetails")
  class CreateCoffeeChatDetails {

    @Test
    @DisplayName("커피챗이 없는 경우 커피챗과 커리어를 저장한다")
    void success() {
      when(coffeeChatRepositoryPort.existsByMemberIdAndActive(MEMBER_ID)).thenReturn(false);
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.createCoffeeChatDetails(
          MEMBER_ID,
          CAREER,
          INTRODUCTION,
          CAREERS,
          SECTIONS,
          BIO,
          TOPIC_TYPES,
          TOPIC,
          MEETING_TYPE,
          GUIDELINE);

      verify(coffeeChatRepositoryPort).save(any(CoffeeChat.class));
      verify(coffeeChatCareerPort).replaceAll(eq(MEMBER_ID), eq(CAREERS));
    }

    @Test
    @DisplayName("이미 활성화된 커피챗이 있으면 예외를 던지고 저장하지 않는다")
    void failWhenAlreadyExists() {
      when(coffeeChatRepositoryPort.existsByMemberIdAndActive(MEMBER_ID)).thenReturn(true);

      assertThatThrownBy(
              () ->
                  service.createCoffeeChatDetails(
                      MEMBER_ID,
                      CAREER,
                      INTRODUCTION,
                      CAREERS,
                      SECTIONS,
                      BIO,
                      TOPIC_TYPES,
                      TOPIC,
                      MEETING_TYPE,
                      GUIDELINE))
          .isInstanceOf(CoffeeChatException.class);

      verify(coffeeChatRepositoryPort, never()).save(any());
      verify(coffeeChatCareerPort, never()).replaceAll(any(), any());
    }

    @Test
    @DisplayName("커리어 목록이 비어 있어도 커피챗은 정상 저장된다")
    void successWithEmptyCareers() {
      when(coffeeChatRepositoryPort.existsByMemberIdAndActive(MEMBER_ID)).thenReturn(false);
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.createCoffeeChatDetails(
          MEMBER_ID,
          CAREER,
          INTRODUCTION,
          List.of(),
          SECTIONS,
          BIO,
          TOPIC_TYPES,
          TOPIC,
          MEETING_TYPE,
          GUIDELINE);

      verify(coffeeChatRepositoryPort).save(any(CoffeeChat.class));
      verify(coffeeChatCareerPort).replaceAll(eq(MEMBER_ID), eq(List.of()));
    }

    @Test
    @DisplayName("저장된 커피챗의 memberId와 career가 요청값과 일치한다")
    void savedCoffeeChatHasCorrectFields() {
      when(coffeeChatRepositoryPort.existsByMemberIdAndActive(MEMBER_ID)).thenReturn(false);
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.createCoffeeChatDetails(
          MEMBER_ID,
          CAREER,
          INTRODUCTION,
          CAREERS,
          SECTIONS,
          BIO,
          TOPIC_TYPES,
          TOPIC,
          MEETING_TYPE,
          GUIDELINE);

      verify(coffeeChatRepositoryPort)
          .save(
              org.mockito.ArgumentMatchers.argThat(
                  cc ->
                      cc.memberId().equals(MEMBER_ID)
                          && cc.career() == CAREER
                          && Boolean.TRUE.equals(cc.isCoffeeChatActivate())));
    }
  }

  // ======================================================
  // updateCoffeeChatDetails
  // ======================================================

  @Nested
  @DisplayName("updateCoffeeChatDetails")
  class UpdateCoffeeChatDetails {

    @Test
    @DisplayName("등록된 커피챗이 있으면 정보를 갱신하고 커리어도 교체한다")
    void success() {
      when(coffeeChatRepositoryPort.findByMemberId(MEMBER_ID))
          .thenReturn(Optional.of(existingCoffeeChat()));
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.updateCoffeeChatDetails(
          MEMBER_ID,
          Career.FREELANCER,
          "새 소개",
          CAREERS,
          SECTIONS,
          "새 바이오",
          TOPIC_TYPES,
          "새 토픽",
          MeetingType.OFFLINE,
          "새 가이드라인");

      verify(coffeeChatRepositoryPort).save(any(CoffeeChat.class));
      verify(coffeeChatCareerPort).replaceAll(eq(MEMBER_ID), eq(CAREERS));
    }

    @Test
    @DisplayName("등록된 커피챗이 없으면 예외를 던지고 저장하지 않는다")
    void failWhenNotRegistered() {
      when(coffeeChatRepositoryPort.findByMemberId(MEMBER_ID)).thenReturn(Optional.empty());

      assertThatThrownBy(
              () ->
                  service.updateCoffeeChatDetails(
                      MEMBER_ID,
                      CAREER,
                      INTRODUCTION,
                      CAREERS,
                      SECTIONS,
                      BIO,
                      TOPIC_TYPES,
                      TOPIC,
                      MEETING_TYPE,
                      GUIDELINE))
          .isInstanceOf(CoffeeChatException.class);

      verify(coffeeChatRepositoryPort, never()).save(any());
      verify(coffeeChatCareerPort, never()).replaceAll(any(), any());
    }

    @Test
    @DisplayName("수정 후 저장되는 커피챗의 career가 새 값으로 바뀐다")
    void updatedCareerIsReflected() {
      when(coffeeChatRepositoryPort.findByMemberId(MEMBER_ID))
          .thenReturn(Optional.of(existingCoffeeChat()));
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.updateCoffeeChatDetails(
          MEMBER_ID,
          Career.FREELANCER,
          INTRODUCTION,
          CAREERS,
          SECTIONS,
          BIO,
          TOPIC_TYPES,
          TOPIC,
          MEETING_TYPE,
          GUIDELINE);

      verify(coffeeChatRepositoryPort)
          .save(org.mockito.ArgumentMatchers.argThat(cc -> cc.career() == Career.FREELANCER));
    }

    @Test
    @DisplayName("커리어 목록이 비어 있어도 커피챗 수정은 정상 처리된다")
    void successWithEmptyCareers() {
      when(coffeeChatRepositoryPort.findByMemberId(MEMBER_ID))
          .thenReturn(Optional.of(existingCoffeeChat()));
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

      service.updateCoffeeChatDetails(
          MEMBER_ID,
          CAREER,
          INTRODUCTION,
          List.of(),
          SECTIONS,
          BIO,
          TOPIC_TYPES,
          TOPIC,
          MEETING_TYPE,
          GUIDELINE);

      verify(coffeeChatRepositoryPort).save(any(CoffeeChat.class));
      verify(coffeeChatCareerPort).replaceAll(eq(MEMBER_ID), eq(List.of()));
    }
  }

  // ======================================================
  // adapter 예외 전파
  // ======================================================

  @Nested
  @DisplayName("adapter 예외 전파")
  class AdapterExceptionPropagation {

    @Test
    @DisplayName("createCoffeeChatDetails: career adapter가 UserException을 던지면 서비스도 전파한다")
    void createPropagatesUserExceptionFromCareerAdapter() {
      when(coffeeChatRepositoryPort.existsByMemberIdAndActive(MEMBER_ID)).thenReturn(false);
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));
      doThrow(new UserException(UserFailure.MULTIPLE_CURRENT_CAREERS))
          .when(coffeeChatCareerPort)
          .replaceAll(any(), any());

      assertThatThrownBy(
              () ->
                  service.createCoffeeChatDetails(
                      MEMBER_ID,
                      CAREER,
                      INTRODUCTION,
                      CAREERS,
                      SECTIONS,
                      BIO,
                      TOPIC_TYPES,
                      TOPIC,
                      MEETING_TYPE,
                      GUIDELINE))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("updateCoffeeChatDetails: career adapter가 UserException을 던지면 서비스도 전파한다")
    void updatePropagatesUserExceptionFromCareerAdapter() {
      when(coffeeChatRepositoryPort.findByMemberId(MEMBER_ID))
          .thenReturn(Optional.of(existingCoffeeChat()));
      when(coffeeChatRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));
      doThrow(new UserException(UserFailure.INVALID_CAREER_DATE))
          .when(coffeeChatCareerPort)
          .replaceAll(any(), any());

      assertThatThrownBy(
              () ->
                  service.updateCoffeeChatDetails(
                      MEMBER_ID,
                      CAREER,
                      INTRODUCTION,
                      CAREERS,
                      SECTIONS,
                      BIO,
                      TOPIC_TYPES,
                      TOPIC,
                      MEETING_TYPE,
                      GUIDELINE))
          .isInstanceOf(UserException.class);
    }
  }
}
