package org.sopt.makers.domain.playground.sopmodam.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.sopt.makers.domain.playground.sopmodam.SopmodamAssertions.assertFailure;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamNotificationTargetType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamUserPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamVoteRepositoryPort;

class SopmodamAdminServiceTest {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");
  private static final LocalDate TODAY = LocalDate.of(2026, 10, 10);
  private static final Long ROUND_ID = 1L;
  private static final Long QUESTION_ID = 10L;
  private static final int ROUND_GENERATION = 37;

  private final SopmodamRoundRepositoryPort roundPort = mock(SopmodamRoundRepositoryPort.class);
  private final SopmodamQuestionRepositoryPort questionPort =
      mock(SopmodamQuestionRepositoryPort.class);
  private final SopmodamVoteRepositoryPort votePort = mock(SopmodamVoteRepositoryPort.class);
  private final SopmodamAnswerRepositoryPort answerPort = mock(SopmodamAnswerRepositoryPort.class);
  private final SopmodamUserPort userPort = mock(SopmodamUserPort.class);

  private final SopmodamReader reader =
      new SopmodamReader(roundPort, questionPort, answerPort, userPort);
  private final SopmodamAdminService adminService =
      new SopmodamAdminService(
          roundPort,
          questionPort,
          votePort,
          answerPort,
          userPort,
          reader,
          new SopmodamFinalQuestionSelector(roundPort, questionPort, reader),
          new SopmodamMemberPolicy(),
          new SopmodamRoundPolicy(),
          Clock.fixed(TODAY.atTime(9, 0).atZone(KST).toInstant(), KST));

  @Nested
  @DisplayName("회차 생성")
  class CreateRound {

    @Test
    @DisplayName("일정과 질문을 저장하고, 질문은 입력 순서대로 등록한다")
    void 정상_생성() {
      SopmodamRoundCommand command = command(TODAY.plusDays(1));
      SopmodamRound saved = roundStartingIn(1);
      when(roundPort.save(any())).thenReturn(saved);

      adminService.createRound(command, List.of("질문 A", "질문 B"));

      verify(roundPort)
          .save(
              SopmodamRound.create(
                  ROUND_GENERATION,
                  "SOPT 첫 협업",
                  command.voteStartAt(),
                  command.voteEndAt(),
                  command.answerEndAt(),
                  null));
      verify(questionPort)
          .saveAll(
              List.of(
                  SopmodamQuestion.create(ROUND_ID, "질문 A"),
                  SopmodamQuestion.create(ROUND_ID, "질문 B")));
    }

    @Test
    @DisplayName("일정 순서가 어긋나면 400 이고 저장하지 않는다")
    void 일정_순서_오류면_400() {
      LocalDateTime voteStartAt = TODAY.plusDays(1).atStartOfDay();
      SopmodamRoundCommand command =
          new SopmodamRoundCommand(
              ROUND_GENERATION,
              "SOPT 첫 협업",
              voteStartAt,
              voteStartAt,
              voteStartAt.plusDays(26),
              null);

      assertFailure(
          () -> adminService.createRound(command, List.of("질문 A", "질문 B")),
          SopmodamFailure.INVALID_SCHEDULE_ORDER);
      verify(roundPort, never()).save(any());
    }

    @Test
    @DisplayName("다른 회차와 일정이 겹치면 409 이고 저장하지 않는다")
    void 일정이_겹치면_409() {
      SopmodamRoundCommand command = command(TODAY.plusDays(1));
      when(roundPort.existsOverlapping(command.voteStartAt(), command.answerEndAt()))
          .thenReturn(true);

      assertFailure(
          () -> adminService.createRound(command, List.of("질문 A", "질문 B")),
          SopmodamFailure.OVERLAPPING_ROUND);
      verify(roundPort, never()).save(any());
    }

    @Test
    @DisplayName("답변 공개 마감을 함께 저장한다")
    void 공개_마감_저장() {
      LocalDateTime revealEndAt = TODAY.plusDays(40).atStartOfDay();
      SopmodamRoundCommand command = command(TODAY.plusDays(1), revealEndAt);
      when(roundPort.save(any())).thenReturn(roundStartingIn(1));

      adminService.createRound(command, List.of("질문 A", "질문 B"));

      verify(roundPort)
          .save(
              SopmodamRound.create(
                  ROUND_GENERATION,
                  "SOPT 첫 협업",
                  command.voteStartAt(),
                  command.voteEndAt(),
                  command.answerEndAt(),
                  revealEndAt));
    }

    @Test
    @DisplayName("답변 공개 마감이 답변 마감보다 늦지 않으면 400 이고 저장하지 않는다")
    void 공개_마감이_답변_마감보다_늦지_않으면_400() {
      SopmodamRoundCommand command =
          command(TODAY.plusDays(1), TODAY.plusDays(1).atStartOfDay().plusDays(26));

      assertFailure(
          () -> adminService.createRound(command, List.of("질문 A", "질문 B")),
          SopmodamFailure.INVALID_REVEAL_END_AT);
      verify(roundPort, never()).save(any());
    }
  }

  @Nested
  @DisplayName("회차 수정")
  class UpdateRound {

    @Test
    @DisplayName("답변 공개 마감을 보내지 않으면 null 로 덮어써 공개 마감을 지운다")
    void 공개_마감_미입력이면_지운다() {
      SopmodamRound round = revealEndingAt(revealedRound(), TODAY.plusDays(5).atStartOfDay());
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));

      adminService.updateRound(ROUND_ID, commandOf(round, null));

      verify(roundPort)
          .update(
              ROUND_ID,
              round.generation(),
              round.eventName(),
              round.voteStartAt(),
              round.voteEndAt(),
              round.answerEndAt(),
              null);
    }

    @Test
    @DisplayName("공개 마감이 지난 회차도 공개 마감을 다시 늦출 수 있다")
    void 공개_마감이_지난_회차도_수정_가능() {
      SopmodamRound round = revealEndingAt(revealedRound(), TODAY.atStartOfDay());
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
      LocalDateTime reopenedUntil = TODAY.plusDays(7).atStartOfDay();

      adminService.updateRound(ROUND_ID, commandOf(round, reopenedUntil));

      verify(roundPort)
          .update(
              ROUND_ID,
              round.generation(),
              round.eventName(),
              round.voteStartAt(),
              round.voteEndAt(),
              round.answerEndAt(),
              reopenedUntil);
    }

    @Test
    @DisplayName("답변 공개 마감이 답변 마감보다 늦지 않으면 400 이고 수정하지 않는다")
    void 공개_마감이_답변_마감보다_늦지_않으면_400() {
      SopmodamRound round = revealedRound();
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));

      assertFailure(
          () -> adminService.updateRound(ROUND_ID, commandOf(round, round.answerEndAt())),
          SopmodamFailure.INVALID_REVEAL_END_AT);
      verify(roundPort, never()).update(anyLong(), any(), any(), any(), any(), any(), any());
    }
  }

  @Nested
  @DisplayName("최종 질문 지정")
  class SelectQuestion {

    @Test
    @DisplayName("답변 모집 기간이면 질문 선정 표시와 회차의 최종 질문을 함께 바꾼다")
    void 정상_지정() {
      SopmodamRound round = answeringRound();
      SopmodamQuestion target = question(2L, round, "질문 2");
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(round));
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(selected(round, 2L)));
      when(questionPort.findByIdAndRoundId(2L, ROUND_ID)).thenReturn(Optional.of(target));
      when(questionPort.findAllByRoundId(ROUND_ID)).thenReturn(List.of(target));

      SopmodamRoundDetail detail = adminService.selectQuestion(ROUND_ID, 2L);

      verify(questionPort).markSelected(ROUND_ID, 2L);
      verify(roundPort).updateSelectedQuestion(ROUND_ID, 2L);
      assertThat(detail.round().selectedQuestionId()).isEqualTo(2L);
      assertThat(detail.needsSelection()).isFalse();
    }

    @Test
    @DisplayName("회차 행을 잠근 뒤에 답변 수를 확인하고 최종 질문을 바꾼다")
    void 회차를_잠근_뒤_답변_수를_확인한다() {
      SopmodamRound round = answeringRound();
      SopmodamQuestion target = question(2L, round, "질문 2");
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(round));
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(selected(round, 2L)));
      when(questionPort.findByIdAndRoundId(2L, ROUND_ID)).thenReturn(Optional.of(target));
      when(questionPort.findAllByRoundId(ROUND_ID)).thenReturn(List.of(target));

      adminService.selectQuestion(ROUND_ID, 2L);

      InOrder order = inOrder(roundPort, answerPort);
      order.verify(roundPort).findByIdForUpdate(ROUND_ID);
      order.verify(answerPort).countByRoundId(ROUND_ID);
      order.verify(roundPort).updateSelectedQuestion(ROUND_ID, 2L);
    }

    @Test
    @DisplayName("투표가 끝나지 않았으면 400")
    void 투표_중이면_400() {
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(roundStartingIn(0)));

      assertFailure(
          () -> adminService.selectQuestion(ROUND_ID, 2L), SopmodamFailure.VOTE_NOT_ENDED);
      verify(roundPort, never()).updateSelectedQuestion(anyLong(), anyLong());
    }

    @Test
    @DisplayName("답변 공개 단계면 400")
    void 공개_단계면_400() {
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(revealedRound()));

      assertFailure(
          () -> adminService.selectQuestion(ROUND_ID, 2L), SopmodamFailure.ALREADY_REVEALED);
    }

    @Test
    @DisplayName("이미 답변이 있으면 409 이고 바꾸지 않는다")
    void 답변이_있으면_409() {
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(answeringRound()));
      when(answerPort.countByRoundId(ROUND_ID)).thenReturn(1L);

      assertFailure(() -> adminService.selectQuestion(ROUND_ID, 2L), SopmodamFailure.ANSWER_EXISTS);
      verify(questionPort, never()).markSelected(anyLong(), anyLong());
      verify(roundPort, never()).updateSelectedQuestion(anyLong(), anyLong());
    }
  }

  @Nested
  @DisplayName("회차 상세 조회")
  class GetRound {

    @Test
    @DisplayName("투표가 끝났는데 동률이라 최종 질문이 없으면 지정이 필요하다고 알려준다")
    void 동률이면_지정_필요() {
      SopmodamRound round = answeringRound();
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, round, "질문 1", 3), question(2L, round, "질문 2", 3)));

      SopmodamRoundDetail detail = adminService.getRound(ROUND_ID);

      assertThat(detail.phase()).isEqualTo(SopmodamPhase.ANSWERING);
      assertThat(detail.totalVoteCount()).isEqualTo(6);
      assertThat(detail.needsSelection()).isTrue();
    }
  }

  @Nested
  @DisplayName("질문 추가")
  class AddQuestion {

    @Test
    @DisplayName("투표 시작 전이면 질문을 저장하고 새 질문이 포함된 회차 상세를 돌려준다")
    void 투표_시작_전이면_추가() {
      SopmodamRound round = roundStartingIn(1);
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(
              List.of(
                  question(10L, round, "기존 질문 1"),
                  question(11L, round, "기존 질문 2"),
                  question(12L, round, "새 질문")));

      SopmodamRoundDetail detail = adminService.addQuestion(ROUND_ID, "새 질문");

      @SuppressWarnings("unchecked")
      ArgumentCaptor<List<SopmodamQuestion>> captor = ArgumentCaptor.forClass(List.class);
      verify(questionPort).saveAll(captor.capture());
      assertThat(captor.getValue()).containsExactly(SopmodamQuestion.create(ROUND_ID, "새 질문"));

      assertThat(detail.round().id()).isEqualTo(ROUND_ID);
      assertThat(detail.phase()).isEqualTo(SopmodamPhase.SCHEDULED);
      assertThat(detail.questions())
          .extracting(SopmodamQuestion::content)
          .containsExactly("기존 질문 1", "기존 질문 2", "새 질문");
    }

    @Test
    @DisplayName("투표가 시작된 회차면 400 이고 질문을 저장하지 않는다")
    void 투표_시작_후면_400() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(roundStartingIn(0)));

      assertFailure(
          () -> adminService.addQuestion(ROUND_ID, "새 질문"), SopmodamFailure.QUESTION_NOT_EDITABLE);
      verify(questionPort, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("회차가 없으면 404 이고 질문을 저장하지 않는다")
    void 회차_없으면_404() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> adminService.addQuestion(ROUND_ID, "새 질문"), SopmodamFailure.NOT_FOUND_ROUND);
      verify(questionPort, never()).saveAll(anyList());
    }
  }

  @Nested
  @DisplayName("질문 수정")
  class UpdateQuestion {

    @Test
    @DisplayName("투표 시작 전이면 질문 내용을 바꾸고 질문이 속한 회차 상세를 돌려준다")
    void 투표_시작_전이면_수정() {
      SopmodamRound round = roundStartingIn(1);
      givenQuestion(round, "기존 질문");
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(
              List.of(question(QUESTION_ID, round, "수정한 질문"), question(11L, round, "다른 질문")));

      SopmodamRoundDetail detail = adminService.updateQuestion(QUESTION_ID, "수정한 질문");

      verify(questionPort).updateContent(QUESTION_ID, "수정한 질문");
      assertThat(detail.round().id()).isEqualTo(ROUND_ID);
      assertThat(detail.phase()).isEqualTo(SopmodamPhase.SCHEDULED);
      assertThat(detail.questions())
          .extracting(SopmodamQuestion::content)
          .containsExactly("수정한 질문", "다른 질문");
    }

    @Test
    @DisplayName("투표가 시작된 회차의 질문이면 400 이고 질문을 바꾸지 않는다")
    void 투표_시작_후면_400() {
      givenQuestion(roundStartingIn(0), "기존 질문");

      assertFailure(
          () -> adminService.updateQuestion(QUESTION_ID, "수정한 질문"),
          SopmodamFailure.QUESTION_NOT_EDITABLE);
      verify(questionPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("질문이 없으면 404 이고 질문을 바꾸지 않는다")
    void 질문_없으면_404() {
      when(questionPort.findById(QUESTION_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> adminService.updateQuestion(QUESTION_ID, "수정한 질문"),
          SopmodamFailure.NOT_FOUND_QUESTION);
      verify(questionPort, never()).updateContent(anyLong(), anyString());
    }
  }

  @Nested
  @DisplayName("질문 삭제")
  class DeleteQuestion {

    @Test
    @DisplayName("투표 시작 전이면 질문을 삭제하고 남은 질문의 회차 상세를 돌려준다")
    void 투표_시작_전이면_삭제() {
      SopmodamRound round = roundStartingIn(1);
      givenQuestion(round, "삭제할 질문");
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(11L, round, "남는 질문 1"), question(12L, round, "남는 질문 2")));

      SopmodamRoundDetail detail = adminService.deleteQuestion(QUESTION_ID);

      verify(questionPort).deleteById(QUESTION_ID);
      assertThat(detail.round().id()).isEqualTo(ROUND_ID);
      assertThat(detail.phase()).isEqualTo(SopmodamPhase.SCHEDULED);
      assertThat(detail.questions())
          .extracting(SopmodamQuestion::content)
          .containsExactly("남는 질문 1", "남는 질문 2");
    }

    @Test
    @DisplayName("투표가 시작된 회차의 질문이면 400 이고 질문을 삭제하지 않는다")
    void 투표_시작_후면_400() {
      givenQuestion(roundStartingIn(0), "삭제할 질문");

      assertFailure(
          () -> adminService.deleteQuestion(QUESTION_ID), SopmodamFailure.QUESTION_NOT_EDITABLE);
      verify(questionPort, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("회차에 질문이 2개뿐이어도 삭제하고 남은 질문을 돌려준다")
    void 질문_2개여도_삭제() {
      SopmodamRound round = roundStartingIn(1);
      givenQuestion(round, "삭제할 질문");
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(11L, round, "남는 질문")));

      SopmodamRoundDetail detail = adminService.deleteQuestion(QUESTION_ID);

      verify(questionPort).deleteById(QUESTION_ID);
      assertThat(detail.questions()).extracting(SopmodamQuestion::content).containsExactly("남는 질문");
    }

    @Test
    @DisplayName("마지막 질문도 삭제하고 빈 질문 목록을 돌려준다")
    void 마지막_질문도_삭제() {
      givenQuestion(roundStartingIn(1), "삭제할 질문");

      SopmodamRoundDetail detail = adminService.deleteQuestion(QUESTION_ID);

      verify(questionPort).deleteById(QUESTION_ID);
      assertThat(detail.phase()).isEqualTo(SopmodamPhase.SCHEDULED);
      assertThat(detail.questions()).isEmpty();
    }

    @Test
    @DisplayName("질문이 없으면 404 이고 질문을 삭제하지 않는다")
    void 질문_없으면_404() {
      when(questionPort.findById(QUESTION_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> adminService.deleteQuestion(QUESTION_ID), SopmodamFailure.NOT_FOUND_QUESTION);
      verify(questionPort, never()).deleteById(anyLong());
    }
  }

  @Nested
  @DisplayName("답변 전체 조회")
  class GetAnswers {

    @Test
    @DisplayName("질문의 isSelected 가 false 여도 회차에 저장된 질문 ID로 조회한다")
    void 회차_선정값_조회() {
      SopmodamRound round = selected(answeringRound(), QUESTION_ID);
      SopmodamQuestion selectedQuestion = question(QUESTION_ID, round, "선정된 질문");
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
      when(questionPort.findByIdAndRoundId(QUESTION_ID, ROUND_ID))
          .thenReturn(Optional.of(selectedQuestion));

      SopmodamAnswerList result = adminService.getAnswers(ROUND_ID);

      assertThat(result.question()).isEqualTo(selectedQuestion);
      verify(questionPort, never()).findAllByRoundId(anyLong());
    }

    @Test
    @DisplayName("최종 질문이 정해지지 않았으면 400")
    void 최종_질문_미선정이면_400() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(roundStartingIn(0)));

      assertFailure(
          () -> adminService.getAnswers(ROUND_ID), SopmodamFailure.FINAL_QUESTION_NOT_SELECTED);
      verifyNoInteractions(answerPort);
    }
  }

  @Nested
  @DisplayName("알림 대상 추출")
  class GetNotificationTargetIds {

    @Test
    @DisplayName("투표 미참여 대상은 투표 기간에만 추출할 수 있다")
    void 투표_미참여는_투표_기간에만() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(answeringRound()));

      assertFailure(
          () ->
              adminService.getNotificationTargetIds(
                  ROUND_ID, SopmodamNotificationTargetType.NOT_VOTED),
          SopmodamFailure.NOT_VOTED_TARGET_OUT_OF_PERIOD);
      verifyNoInteractions(userPort);
    }

    @Test
    @DisplayName("경험담 미작성 대상은 답변 모집 기간에만 추출할 수 있다")
    void 경험담_미작성은_답변_모집_기간에만() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(roundStartingIn(0)));

      assertFailure(
          () ->
              adminService.getNotificationTargetIds(
                  ROUND_ID, SopmodamNotificationTargetType.NOT_ANSWERED),
          SopmodamFailure.NOT_ANSWERED_TARGET_OUT_OF_PERIOD);
      verifyNoInteractions(userPort);
    }

    @Test
    @DisplayName("투표 미참여는 회차 기수 활동 YB·OB 중 투표하지 않은 사용자를 오름차순으로 돌려준다")
    void 투표_미참여_대상() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(roundStartingIn(0)));
      when(userPort.findAllBySoptGeneration(ROUND_GENERATION))
          .thenReturn(
              List.of(
                  user(5L, 37, 37), user(3L, 37, 35, 37), user(4L, 37, 37), user(9L, 38, 37, 38)));
      when(votePort.findMemberIdsByRoundId(ROUND_ID)).thenReturn(List.of(4L));

      List<Long> targetIds =
          adminService.getNotificationTargetIds(ROUND_ID, SopmodamNotificationTargetType.NOT_VOTED);

      assertThat(targetIds).containsExactly(3L, 5L);
    }

    @Test
    @DisplayName("경험담 대상은 활동 OB 와 34기 이후 명예기수이고, 여러 기수에 나온 사용자는 한 번만 담는다")
    void 경험담_대상() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(answeringRound()));
      givenAnswerTargetCandidates();

      List<Long> targetIds =
          adminService.getNotificationTargetIds(
              ROUND_ID, SopmodamNotificationTargetType.ANSWER_TARGET);

      assertThat(targetIds).containsExactly(2L, 10L, 11L);
    }

    @Test
    @DisplayName("경험담 미작성은 경험담 대상 중 답변하지 않은 사용자다")
    void 경험담_미작성_대상() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(answeringRound()));
      givenAnswerTargetCandidates();
      when(answerPort.findMemberIdsByRoundId(ROUND_ID)).thenReturn(List.of(10L));

      List<Long> targetIds =
          adminService.getNotificationTargetIds(
              ROUND_ID, SopmodamNotificationTargetType.NOT_ANSWERED);

      assertThat(targetIds).containsExactly(2L, 11L);
    }

    private void givenAnswerTargetCandidates() {
      SopmodamUser activeOb = user(2L, 37, 35, 37);
      when(userPort.findAllBySoptGeneration(34)).thenReturn(List.of(user(10L, 34, 34)));
      when(userPort.findAllBySoptGeneration(35)).thenReturn(List.of(user(11L, 35, 35), activeOb));
      when(userPort.findAllBySoptGeneration(36)).thenReturn(List.of());
      when(userPort.findAllBySoptGeneration(37))
          .thenReturn(List.of(user(1L, 37, 37), activeOb, user(9L, 38, 37, 38)));
    }
  }

  private void givenQuestion(SopmodamRound round, String content) {
    when(questionPort.findById(QUESTION_ID))
        .thenReturn(Optional.of(question(QUESTION_ID, round, content)));
    when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
  }

  private static SopmodamRoundCommand command(LocalDate voteStartDate) {
    return command(voteStartDate, null);
  }

  private static SopmodamRoundCommand command(LocalDate voteStartDate, LocalDateTime revealEndAt) {
    LocalDateTime voteStartAt = voteStartDate.atStartOfDay();
    return new SopmodamRoundCommand(
        ROUND_GENERATION,
        "SOPT 첫 협업",
        voteStartAt,
        voteStartAt.plusDays(5),
        voteStartAt.plusDays(26),
        revealEndAt);
  }

  private static SopmodamRoundCommand commandOf(SopmodamRound round, LocalDateTime revealEndAt) {
    return new SopmodamRoundCommand(
        round.generation(),
        round.eventName(),
        round.voteStartAt(),
        round.voteEndAt(),
        round.answerEndAt(),
        revealEndAt);
  }

  // 오늘로부터 days 일 뒤 00:00 에 투표가 시작되는 회차. 0 이면 오늘 00:00 에 이미 시작됐다
  private static SopmodamRound roundStartingIn(int days) {
    LocalDateTime voteStartAt = TODAY.plusDays(days).atStartOfDay();
    return new SopmodamRound(
        ROUND_ID,
        ROUND_GENERATION,
        "SOPT 첫 협업",
        voteStartAt,
        voteStartAt.plusDays(5),
        null,
        voteStartAt.plusDays(26),
        null);
  }

  private static SopmodamRound answeringRound() {
    LocalDateTime voteStartAt = TODAY.minusDays(10).atStartOfDay();
    return new SopmodamRound(
        ROUND_ID,
        ROUND_GENERATION,
        "SOPT 첫 협업",
        voteStartAt,
        TODAY.minusDays(1).atStartOfDay(),
        null,
        TODAY.plusDays(10).atStartOfDay(),
        null);
  }

  private static SopmodamRound revealedRound() {
    return new SopmodamRound(
        ROUND_ID,
        ROUND_GENERATION,
        "SOPT 첫 협업",
        TODAY.minusDays(30).atStartOfDay(),
        TODAY.minusDays(20).atStartOfDay(),
        null,
        TODAY.minusDays(1).atStartOfDay(),
        null);
  }

  private static SopmodamRound selected(SopmodamRound round, Long questionId) {
    return new SopmodamRound(
        round.id(),
        round.generation(),
        round.eventName(),
        round.voteStartAt(),
        round.voteEndAt(),
        questionId,
        round.answerEndAt(),
        round.revealEndAt());
  }

  private static SopmodamRound revealEndingAt(SopmodamRound round, LocalDateTime revealEndAt) {
    return new SopmodamRound(
        round.id(),
        round.generation(),
        round.eventName(),
        round.voteStartAt(),
        round.voteEndAt(),
        round.selectedQuestionId(),
        round.answerEndAt(),
        revealEndAt);
  }

  private static SopmodamQuestion question(Long id, SopmodamRound round, String content) {
    return question(id, round, content, 0);
  }

  private static SopmodamQuestion question(
      Long id, SopmodamRound round, String content, int voteCount) {
    return new SopmodamQuestion(id, round.id(), content, false, voteCount);
  }

  private static SopmodamUser user(Long userId, int lastGeneration, int... soptGenerations) {
    List<SopmodamUser.Activity> activities =
        Arrays.stream(soptGenerations)
            .mapToObj(generation -> new SopmodamUser.Activity(generation, true))
            .toList();
    return new SopmodamUser(userId, lastGeneration, activities);
  }
}
