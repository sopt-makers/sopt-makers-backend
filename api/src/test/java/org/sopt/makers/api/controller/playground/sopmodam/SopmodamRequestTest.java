package org.sopt.makers.api.controller.playground.sopmodam;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamQuestionRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundCreateRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundUpdateRequest;

class SopmodamRequestTest {

  private static final LocalDateTime VOTE_START_AT = LocalDateTime.of(2026, 10, 10, 0, 0);
  private static final LocalDateTime VOTE_END_AT = LocalDateTime.of(2026, 10, 15, 0, 0);
  private static final LocalDateTime ANSWER_END_AT = LocalDateTime.of(2026, 11, 5, 0, 0);

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  @DisplayName("질문 요청은 앞뒤 공백을 제거한 뒤 검증한다")
  void questionIsStripped() {
    SopmodamQuestionRequest request = new SopmodamQuestionRequest("  새 질문\n");

    assertThat(request.content()).isEqualTo("새 질문");
    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  @DisplayName("질문 요청은 공백만 있으면 검증에 실패한다")
  void blankQuestionIsRejected() {
    assertThat(validator.validate(new SopmodamQuestionRequest("   ")))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("필요한 값이 없습니다");
  }

  @Test
  @DisplayName("회차 생성 요청은 회차 주제와 각 질문의 앞뒤 공백을 제거한다")
  void roundCreateIsStripped() {
    SopmodamRoundCreateRequest request =
        new SopmodamRoundCreateRequest(
            37,
            " SOPT 첫 협업 ",
            VOTE_START_AT,
            VOTE_END_AT,
            ANSWER_END_AT,
            null,
            List.of(" 질문 1", "질문 2 "));

    assertThat(request.eventName()).isEqualTo("SOPT 첫 협업");
    assertThat(request.questions()).containsExactly("질문 1", "질문 2");
  }

  @Test
  @DisplayName("회차 생성 요청은 질문이 2개 미만이면 검증에 실패한다")
  void roundCreateNeedsTwoQuestions() {
    SopmodamRoundCreateRequest request =
        new SopmodamRoundCreateRequest(
            37, "SOPT 첫 협업", VOTE_START_AT, VOTE_END_AT, ANSWER_END_AT, null, List.of("질문 1"));

    assertThat(validator.validate(request))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("질문은 2개 이상이어야 합니다.");
  }

  @Test
  @DisplayName("회차 수정 요청은 회차 주제의 앞뒤 공백을 제거한다")
  void roundUpdateIsStripped() {
    SopmodamRoundUpdateRequest request =
        new SopmodamRoundUpdateRequest(
            37, " SOPT 첫 협업 ", VOTE_START_AT, VOTE_END_AT, ANSWER_END_AT, null);

    assertThat(request.eventName()).isEqualTo("SOPT 첫 협업");
  }

  @Test
  @DisplayName("답변 공개 마감은 선택값이고, 입력하면 명령으로 그대로 전달한다")
  void revealEndAtIsOptional() {
    LocalDateTime revealEndAt = ANSWER_END_AT.plusDays(15);
    SopmodamRoundCreateRequest withoutRevealEnd =
        new SopmodamRoundCreateRequest(
            37,
            "SOPT 첫 협업",
            VOTE_START_AT,
            VOTE_END_AT,
            ANSWER_END_AT,
            null,
            List.of("질문 1", "질문 2"));
    SopmodamRoundUpdateRequest withRevealEnd =
        new SopmodamRoundUpdateRequest(
            37, "SOPT 첫 협업", VOTE_START_AT, VOTE_END_AT, ANSWER_END_AT, revealEndAt);

    assertThat(validator.validate(withoutRevealEnd)).isEmpty();
    assertThat(withoutRevealEnd.toCommand().revealEndAt()).isNull();
    assertThat(withRevealEnd.toCommand().revealEndAt()).isEqualTo(revealEndAt);
  }
}
