package org.sopt.makers.domain.playground.sopmodam.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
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
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamCardType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamUserPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamVoteRepositoryPort;

// 검사 순서가 응답 코드를 결정하므로, 앞 단계에서 실패하면 뒤 단계의 조회·저장이 일어나지 않는지도 검증한다
class SopmodamServiceTest {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");
  private static final LocalDate TODAY = LocalDate.of(2026, 10, 10);
  private static final Long ROUND_ID = 1L;
  private static final Long USER_ID = 100L;
  private static final int ROUND_GENERATION = 37;

  private final SopmodamRoundRepositoryPort roundPort = mock(SopmodamRoundRepositoryPort.class);
  private final SopmodamQuestionRepositoryPort questionPort =
      mock(SopmodamQuestionRepositoryPort.class);
  private final SopmodamVoteRepositoryPort votePort = mock(SopmodamVoteRepositoryPort.class);
  private final SopmodamAnswerRepositoryPort answerPort = mock(SopmodamAnswerRepositoryPort.class);
  private final SopmodamUserPort userPort = mock(SopmodamUserPort.class);

  private final SopmodamReader reader =
      new SopmodamReader(roundPort, questionPort, answerPort, userPort);
  private final SopmodamService sopmodamService =
      new SopmodamService(
          roundPort,
          questionPort,
          votePort,
          answerPort,
          reader,
          new SopmodamFinalQuestionSelector(roundPort, questionPort, reader),
          new SopmodamMemberPolicy(),
          new SopmodamRoundPolicy(),
          Clock.fixed(TODAY.atTime(9, 0).atZone(KST).toInstant(), KST));

  @Nested
  @DisplayName("투표 화면 조회")
  class GetQuestions {

    @Test
    @DisplayName("회차가 없으면 404 이고 사용자를 조회하지 않는다")
    void 회차가_없으면_404() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> sopmodamService.getQuestions(USER_ID, ROUND_ID), SopmodamFailure.NOT_FOUND_ROUND);
      verifyNoInteractions(userPort, questionPort, votePort);
    }

    @Test
    @DisplayName("명예기수는 403 이고 질문·투표를 조회하지 않는다")
    void 명예기수는_403() {
      givenRound(votingRound());
      givenUser(honorary());

      assertFailure(
          () -> sopmodamService.getQuestions(USER_ID, ROUND_ID), SopmodamFailure.VOTE_NOT_ALLOWED);
      verifyNoInteractions(questionPort, votePort);
    }

    @Test
    @DisplayName("회차 기수보다 뒤 기수인 사용자는 403")
    void 뒤_기수_사용자는_403() {
      givenRound(votingRound());
      givenUser(laterGeneration());

      assertFailure(
          () -> sopmodamService.getQuestions(USER_ID, ROUND_ID), SopmodamFailure.VOTE_NOT_ALLOWED);
    }

    @Test
    @DisplayName("명예기수가 시작 전 회차를 조회하면 기간(400)보다 권한(403)이 먼저다")
    void 명예기수_시작_전_회차는_403이_먼저() {
      givenRound(scheduledRound());
      givenUser(honorary());

      assertFailure(
          () -> sopmodamService.getQuestions(USER_ID, ROUND_ID), SopmodamFailure.VOTE_NOT_ALLOWED);
    }

    @Test
    @DisplayName("투표 시작 전 회차는 400 이고 질문을 노출하지 않는다")
    void 투표_시작_전이면_400() {
      givenRound(scheduledRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.getQuestions(USER_ID, ROUND_ID), SopmodamFailure.NOT_VOTING_PERIOD);
      verifyNoInteractions(questionPort, votePort);
    }

    @Test
    @DisplayName("투표 중이고 아직 투표하지 않았으면 투표할 수 있다")
    void 투표_중_투표_전() {
      SopmodamRound round = votingRound();
      givenRound(round);
      givenUser(activeYb());
      givenQuestions();

      SopmodamQuestionList result = sopmodamService.getQuestions(USER_ID, ROUND_ID);

      assertThat(result.roundId()).isEqualTo(ROUND_ID);
      assertThat(result.eventName()).isEqualTo("SOPT 첫 협업");
      assertThat(result.voteEndAt()).isEqualTo(round.voteEndAt());
      assertThat(result.dDay()).isEqualTo(4);
      assertThat(result.canVote()).isTrue();
      assertThat(result.hasVoted()).isFalse();
      assertThat(result.myVoteQuestionId()).isNull();
      assertThat(result.questions())
          .extracting(SopmodamQuestion::id, SopmodamQuestion::content)
          .containsExactly(tuple(1L, "질문 1"), tuple(2L, "질문 2"));
    }

    @Test
    @DisplayName("활동 OB 도 조회할 수 있다")
    void 활동_OB도_조회_가능() {
      givenRound(votingRound());
      givenUser(activeOb());
      givenQuestions();

      assertThat(sopmodamService.getQuestions(USER_ID, ROUND_ID).canVote()).isTrue();
    }

    @Test
    @DisplayName("투표 중이어도 이미 투표했으면 투표할 수 없고, 내가 고른 질문을 내려준다")
    void 투표_중_투표_후() {
      givenRound(votingRound());
      givenUser(activeYb());
      givenQuestions();
      when(votePort.findVotedQuestionId(ROUND_ID, USER_ID)).thenReturn(Optional.of(2L));

      SopmodamQuestionList result = sopmodamService.getQuestions(USER_ID, ROUND_ID);

      assertThat(result.canVote()).isFalse();
      assertThat(result.hasVoted()).isTrue();
      assertThat(result.myVoteQuestionId()).isEqualTo(2L);
      assertThat(result.dDay()).isEqualTo(4);
    }

    @Test
    @DisplayName("투표 마감이 내일 0시면 dDay 는 0 (D-Day)")
    void 마감이_내일_0시면_D_Day() {
      givenRound(round(TODAY.minusDays(1), TODAY.plusDays(1), TODAY.plusDays(20)));
      givenUser(activeYb());
      givenQuestions();

      assertThat(sopmodamService.getQuestions(USER_ID, ROUND_ID).dDay()).isZero();
    }

    @Test
    @DisplayName("투표가 끝난 뒤(답변 모집 중)에도 조회되고, 투표 불가·dDay null 이다")
    void 투표_마감_후_답변_모집_중() {
      givenRound(answeringRound());
      givenUser(activeYb());
      givenQuestions();

      SopmodamQuestionList result = sopmodamService.getQuestions(USER_ID, ROUND_ID);

      assertThat(result.canVote()).isFalse();
      assertThat(result.hasVoted()).isFalse();
      assertThat(result.dDay()).isNull();
      assertThat(result.questions()).hasSize(2);
    }

    @Test
    @DisplayName("답변 공개 단계에서도 조회되고, 내 투표 기록이 유지된다")
    void 답변_공개_단계() {
      givenRound(revealedRound());
      givenUser(activeOb());
      givenQuestions();
      when(votePort.findVotedQuestionId(ROUND_ID, USER_ID)).thenReturn(Optional.of(1L));

      SopmodamQuestionList result = sopmodamService.getQuestions(USER_ID, ROUND_ID);

      assertThat(result.canVote()).isFalse();
      assertThat(result.hasVoted()).isTrue();
      assertThat(result.myVoteQuestionId()).isEqualTo(1L);
      assertThat(result.dDay()).isNull();
    }
  }

  @Nested
  @DisplayName("질문 투표")
  class Vote {

    private static final Long QUESTION_ID = 2L;

    @Test
    @DisplayName("활동 기수가 투표 기간에 회차 소속 질문에 처음 투표하면 저장하고 득표수를 올린다")
    void 정상_투표() {
      givenRound(votingRound());
      givenUser(activeYb());
      givenQuestionInRound(question(QUESTION_ID, "질문 2", 0));

      sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID);

      verify(votePort).save(SopmodamQuestionVote.create(ROUND_ID, QUESTION_ID, USER_ID));
      verify(questionPort).increaseVoteCount(QUESTION_ID);
    }

    @Test
    @DisplayName("회차가 없으면 404 이고 사용자를 조회하지 않는다")
    void 회차가_없으면_404() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_FOUND_ROUND);
      verifyNoInteractions(userPort, votePort);
    }

    @Test
    @DisplayName("사용자가 없으면 404 이고 저장하지 않는다")
    void 사용자가_없으면_404() {
      givenRound(votingRound());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_FOUND_USER);
      verifyNoInteractions(questionPort, votePort);
    }

    @Test
    @DisplayName("명예기수는 403 이고 질문을 조회하지 않는다")
    void 명예기수는_403() {
      givenRound(votingRound());
      givenUser(honorary());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.VOTE_NOT_ALLOWED);
      verifyNoInteractions(questionPort, votePort);
    }

    @Test
    @DisplayName("회차 기수보다 뒤 기수인 사용자는 403")
    void 뒤_기수_사용자는_403() {
      givenRound(votingRound());
      givenUser(laterGeneration());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.VOTE_NOT_ALLOWED);
      verifyNoInteractions(votePort);
    }

    @Test
    @DisplayName("명예기수가 마감된 회차에 투표하면 기간(400)보다 권한(403)이 먼저다")
    void 명예기수_마감_회차는_403이_먼저() {
      givenRound(answeringRound());
      givenUser(honorary());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.VOTE_NOT_ALLOWED);
    }

    @Test
    @DisplayName("투표 시작 전이면 400 이고 질문을 조회하지 않는다")
    void 투표_시작_전이면_400() {
      givenRound(scheduledRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_VOTING_PERIOD);
      verifyNoInteractions(questionPort, votePort);
    }

    @Test
    @DisplayName("투표가 끝났으면 400")
    void 투표_마감_후면_400() {
      givenRound(answeringRound());
      givenUser(activeOb());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_VOTING_PERIOD);
      verifyNoInteractions(votePort);
    }

    @Test
    @DisplayName("답변 공개 단계에서도 400")
    void 답변_공개_단계면_400() {
      givenRound(revealedRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_VOTING_PERIOD);
      verifyNoInteractions(votePort);
    }

    @Test
    @DisplayName("질문이 없거나 다른 회차의 질문이면 404 이고 중복 투표 검사로 넘어가지 않는다")
    void 회차_소속_질문이_아니면_404() {
      givenRound(votingRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.NOT_FOUND_QUESTION_IN_ROUND);
      verifyNoInteractions(votePort);
    }

    @Test
    @DisplayName("이번 회차에 이미 투표했으면 다른 질문이어도 409 이고 저장하지 않는다")
    void 이미_투표했으면_409() {
      givenRound(votingRound());
      givenUser(activeYb());
      givenQuestionInRound(question(QUESTION_ID, "질문 2", 0));
      when(votePort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);

      assertFailure(
          () -> sopmodamService.vote(USER_ID, ROUND_ID, QUESTION_ID),
          SopmodamFailure.ALREADY_VOTED);
      verify(votePort, never()).save(any());
      verify(questionPort, never()).increaseVoteCount(anyLong());
    }
  }

  @Nested
  @DisplayName("홈 카드 조회")
  class GetCurrentCard {

    @Test
    @DisplayName("현재 회차가 없으면 카드가 없고 사용자를 조회하지 않는다")
    void 현재_회차가_없으면_카드_없음() {
      when(roundPort.findCurrent(any(LocalDateTime.class))).thenReturn(Optional.empty());

      assertThat(sopmodamService.getCurrentCard(USER_ID)).isEmpty();
      verifyNoInteractions(userPort);
    }

    @Test
    @DisplayName("답변 공개 마감 시각 정각부터 카드가 없고 사용자를 조회하지 않는다")
    void 공개_마감이_지나면_카드_없음() {
      givenCurrentRound(revealEndingAt(revealedRound(), TODAY.atTime(9, 0)));

      assertThat(sopmodamService.getCurrentCard(USER_ID)).isEmpty();
      verifyNoInteractions(userPort, questionPort, votePort, answerPort);
    }

    @Test
    @DisplayName("답변 공개 마감 직전에는 공개 카드를 보여준다")
    void 공개_마감_직전이면_공개_카드() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 5);
      givenCurrentRound(
          revealEndingAt(selected(revealedRound(), finalQuestion), TODAY.atTime(9, 0, 1)));
      givenQuestionInRound(finalQuestion);
      givenUser(activeOb());

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.cardType()).isEqualTo(SopmodamCardType.REVEALED);
    }

    @Test
    @DisplayName("투표 중인 회차의 명예기수는 카드가 없고 투표·질문을 조회하지 않는다")
    void 투표_중_명예기수는_카드_없음() {
      givenCurrentRound(votingRound());
      givenUser(honorary());

      assertThat(sopmodamService.getCurrentCard(USER_ID)).isEmpty();
      verifyNoInteractions(questionPort, votePort, answerPort);
    }

    @Test
    @DisplayName("투표 중이고 아직 투표하지 않았으면 투표 카드에서 투표할 수 있다")
    void 투표_중_투표_전() {
      SopmodamRound round = votingRound();
      givenCurrentRound(round);
      givenUser(activeYb());

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.roundId()).isEqualTo(ROUND_ID);
      assertThat(card.eventName()).isEqualTo("SOPT 첫 협업");
      assertThat(card.phase()).isEqualTo(SopmodamPhase.VOTING);
      assertThat(card.cardType()).isEqualTo(SopmodamCardType.VOTE);
      assertThat(card.voteEndAt()).isEqualTo(round.voteEndAt());
      assertThat(card.answerEndAt()).isEqualTo(round.answerEndAt());
      assertThat(card.dDay()).isEqualTo(4);
      assertThat(card.selectedQuestion()).isNull();
      assertThat(card.canVote()).isTrue();
      assertThat(card.hasVoted()).isFalse();
      assertThat(card.canAnswer()).isFalse();
      assertThat(card.hasAnswered()).isFalse();
      assertThat(card.answerCount()).isNull();
      verifyNoInteractions(questionPort);
      verify(answerPort).existsByRoundIdAndMemberId(ROUND_ID, USER_ID);
    }

    @Test
    @DisplayName("활동 OB 가 이미 투표했으면 투표 카드에서 투표할 수 없다")
    void 투표_중_투표_후() {
      givenCurrentRound(votingRound());
      givenUser(activeOb());
      when(votePort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.cardType()).isEqualTo(SopmodamCardType.VOTE);
      assertThat(card.canVote()).isFalse();
      assertThat(card.hasVoted()).isTrue();
    }

    @Test
    @DisplayName("답변 모집 중 활동 YB 는 답변 준비 중 카드이고, 답변 마감 기준 dDay 와 최종 질문을 내려준다")
    void 답변_모집_중_활동_YB() {
      SopmodamQuestion finalQuestion = question(2L, "질문 2", 5);
      givenCurrentRound(selected(answeringRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(activeYb());
      when(votePort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.phase()).isEqualTo(SopmodamPhase.ANSWERING);
      assertThat(card.cardType()).isEqualTo(SopmodamCardType.ANSWER_PREPARING);
      assertThat(card.dDay()).isEqualTo(9);
      assertThat(card.selectedQuestion()).isEqualTo(finalQuestion);
      assertThat(card.canVote()).isFalse();
      assertThat(card.canAnswer()).isFalse();
      assertThat(card.hasAnswered()).isFalse();
      assertThat(card.answerCount()).isNull();
      assertThat(card.hasVoted()).isTrue();
      verify(answerPort).existsByRoundIdAndMemberId(ROUND_ID, USER_ID);
    }

    @Test
    @DisplayName("답변 모집 중 활동 OB 가 아직 답변하지 않았으면 답변할 수 있다")
    void 답변_모집_중_활동_OB_답변_전() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 5);
      givenCurrentRound(selected(answeringRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(activeOb());

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.cardType()).isEqualTo(SopmodamCardType.ANSWER_COLLECTING);
      assertThat(card.selectedQuestion()).isEqualTo(finalQuestion);
      assertThat(card.canAnswer()).isTrue();
      assertThat(card.hasAnswered()).isFalse();
      assertThat(card.hasVoted()).isFalse();
      assertThat(card.answerCount()).isNull();
    }

    @Test
    @DisplayName("답변 모집 중 명예기수는 이미 답변했어도 수정할 수 있다")
    void 답변_모집_중_명예기수_답변_후() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 5);
      givenCurrentRound(selected(answeringRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(honorary());
      when(answerPort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.cardType()).isEqualTo(SopmodamCardType.ANSWER_COLLECTING);
      assertThat(card.canAnswer()).isTrue();
      assertThat(card.hasAnswered()).isTrue();
    }

    @Test
    @DisplayName("답변 공개 단계는 답변 수를 내려주고 dDay 는 null 이다")
    void 답변_공개_단계() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 5);
      givenCurrentRound(selected(revealedRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(activeOb());
      when(answerPort.countByRoundId(ROUND_ID)).thenReturn(12L);
      when(votePort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);
      when(answerPort.existsByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(true);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.phase()).isEqualTo(SopmodamPhase.REVEALED);
      assertThat(card.cardType()).isEqualTo(SopmodamCardType.REVEALED);
      assertThat(card.dDay()).isNull();
      assertThat(card.selectedQuestion()).isEqualTo(finalQuestion);
      assertThat(card.canVote()).isFalse();
      assertThat(card.canAnswer()).isFalse();
      assertThat(card.hasAnswered()).isTrue();
      assertThat(card.hasVoted()).isTrue();
      assertThat(card.answerCount()).isEqualTo(12L);
    }

    @Test
    @DisplayName("회차에 저장된 질문 ID로 조회하고 전체 질문 목록은 조회하지 않는다")
    void 지정된_질문이_최종_질문() {
      SopmodamQuestion finalQuestion = question(2L, "질문 2", 0);
      givenCurrentRound(selected(answeringRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(activeYb());

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.selectedQuestion()).isEqualTo(finalQuestion);
      verify(questionPort, never()).findAllByRoundId(anyLong());
    }

    @Test
    @DisplayName("답변 모집 중 최다 득표가 동률이면 저장하지 않고 카드가 없다")
    void 답변_모집_중_동률이면_카드_없음() {
      SopmodamRound round = answeringRound();
      givenCurrentRound(round);
      givenRound(round);
      givenUser(activeOb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, "질문 1", 5), question(2L, "질문 2", 5)));

      assertThat(sopmodamService.getCurrentCard(USER_ID)).isEmpty();
      verifyNoInteractions(answerPort);
      verify(roundPort, never()).selectQuestionIfAbsent(anyLong(), anyLong());
      verify(questionPort, never()).markSelected(anyLong(), anyLong());
    }

    @Test
    @DisplayName("단독 최다 득표를 저장하고 다시 읽은 질문으로 카드를 반환한다")
    void 단독_최다_득표_자동_선정() {
      SopmodamQuestion winner = question(2L, "질문 2", 5);
      givenCurrentRound(answeringRound());
      givenUser(activeYb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, "질문 1", 3), winner));
      when(roundPort.selectQuestionIfAbsent(ROUND_ID, 2L)).thenReturn(true);
      givenRound(selected(answeringRound(), winner));
      givenQuestionInRound(winner);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.selectedQuestion()).isEqualTo(winner);
      verify(roundPort).selectQuestionIfAbsent(ROUND_ID, 2L);
      verify(questionPort).markSelected(ROUND_ID, 2L);
      verify(roundPort).findById(ROUND_ID);
    }

    @Test
    @DisplayName("다른 요청이 먼저 저장했다면 계산한 후보 대신 실제 저장된 질문을 사용한다")
    void 다른_요청이_선정한_질문_유지() {
      SopmodamQuestion alreadySelected = question(1L, "질문 1", 3);
      givenCurrentRound(answeringRound());
      givenUser(activeYb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(alreadySelected, question(2L, "질문 2", 5)));
      when(roundPort.selectQuestionIfAbsent(ROUND_ID, 2L)).thenReturn(false);
      givenRound(selected(answeringRound(), alreadySelected));
      givenQuestionInRound(alreadySelected);

      SopmodamCurrentCard card = sopmodamService.getCurrentCard(USER_ID).orElseThrow();

      assertThat(card.selectedQuestion()).isEqualTo(alreadySelected);
      verify(questionPort, never()).findByIdAndRoundId(2L, ROUND_ID);
      verify(questionPort, never()).markSelected(anyLong(), anyLong());
    }
  }

  @Nested
  @DisplayName("답변 작성")
  class CreateAnswer {

    private static final String VALID_CONTENT = "솝트에서 배운 협업 경험을 바탕으로 말씀드리겠습니다.";

    @Test
    @DisplayName("활동 OB 가 답변 모집 기간에 유효한 내용으로 처음 작성하면 저장한다")
    void 정상_답변_저장() {
      givenSelectedAnsweringRound();
      givenUser(activeOb());
      SopmodamAnswer saved = savedAnswer(VALID_CONTENT);
      when(answerPort.save(any())).thenReturn(saved);

      SopmodamAnswer result = sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT);

      assertThat(result).isEqualTo(saved);
      verify(answerPort).save(SopmodamAnswer.create(10L, USER_ID, VALID_CONTENT));
    }

    @Test
    @DisplayName("명예기수도 답변할 수 있다")
    void 명예기수도_답변_가능() {
      givenSelectedAnsweringRound();
      givenUser(honorary());
      when(answerPort.save(any())).thenReturn(savedAnswer(VALID_CONTENT));

      assertThat(sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT).id())
          .isEqualTo(10L);
    }

    @Test
    @DisplayName("짧은 내용(1자)도 유효하다")
    void 짧은_내용도_유효하다() {
      givenSelectedAnsweringRound();
      givenUser(activeOb());
      when(answerPort.save(any())).thenReturn(savedAnswer("가"));

      assertThat(sopmodamService.createAnswer(USER_ID, ROUND_ID, "가").content()).isEqualTo("가");
    }

    @Test
    @DisplayName("content 가 null 이면 400 이고 DB 를 조회하지 않는다")
    void content가_null이면_400() {
      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, null),
          SopmodamFailure.ANSWER_TOO_LONG);
      verifyNoInteractions(roundPort, userPort, answerPort);
    }

    @Test
    @DisplayName("content 가 501자 이상이면 400")
    void content가_500자_초과면_400() {
      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, "가".repeat(501)),
          SopmodamFailure.ANSWER_TOO_LONG);
      verifyNoInteractions(roundPort, userPort, answerPort);
    }

    @Test
    @DisplayName("공백으로만 이루어진 content 는 400")
    void 공백만_이루어진_content는_400() {
      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, " ".repeat(100)),
          SopmodamFailure.ANSWER_BLANK);
      verifyNoInteractions(roundPort, userPort, answerPort);
    }

    @Test
    @DisplayName("탭·줄바꿈으로만 이루어진 content 도 400")
    void 탭_줄바꿈만_이루어진_content는_400() {
      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, "\t\n\r"),
          SopmodamFailure.ANSWER_BLANK);
      verifyNoInteractions(roundPort, userPort, answerPort);
    }

    @Test
    @DisplayName("내용 검증 통과 후 회차가 없으면 404 이고 사용자를 조회하지 않는다")
    void 회차가_없으면_404() {
      when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.NOT_FOUND_ROUND);
      verifyNoInteractions(userPort, questionPort, answerPort);
    }

    @Test
    @DisplayName("사용자가 없으면 404 이고 저장하지 않는다")
    void 사용자가_없으면_404() {
      givenLockedRound(answeringRound());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.NOT_FOUND_USER);
      verifyNoInteractions(questionPort, answerPort);
    }

    @Test
    @DisplayName("활동 YB 는 403 이고 phase 검사로 넘어가지 않는다")
    void 활동_YB는_403() {
      givenLockedRound(answeringRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.ANSWER_NOT_ALLOWED);
      verifyNoInteractions(questionPort, answerPort);
    }

    @Test
    @DisplayName("회차 기수보다 뒤 기수인 사용자도 403")
    void 뒤_기수_사용자는_403() {
      givenLockedRound(answeringRound());
      givenUser(laterGeneration());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.ANSWER_NOT_ALLOWED);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("권한이 없는 사용자가 투표 기간 회차에 요청해도 권한(403)이 기간(400)보다 먼저다")
    void 활동_YB_투표기간_회차는_403이_먼저() {
      givenLockedRound(votingRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.ANSWER_NOT_ALLOWED);
    }

    @Test
    @DisplayName("투표 기간(VOTING)에는 400")
    void 투표_기간이면_400() {
      givenLockedRound(votingRound());
      givenUser(activeOb());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verifyNoInteractions(questionPort, answerPort);
    }

    @Test
    @DisplayName("투표 시작 전(SCHEDULED)이면 400")
    void 투표_시작전이면_400() {
      givenLockedRound(scheduledRound());
      givenUser(activeOb());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verifyNoInteractions(questionPort, answerPort);
    }

    @Test
    @DisplayName("공개 단계(REVEALED)면 400")
    void 공개_단계면_400() {
      givenLockedRound(revealedRound());
      givenUser(activeOb());

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("선정된 질문이 없으면 400 이고 저장으로 넘어가지 않는다")
    void 선정_질문_없으면_400() {
      givenLockedRound(answeringRound());
      givenRound(answeringRound());
      givenUser(activeOb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, "질문 1", 5), question(2L, "질문 2", 5)));

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.FINAL_QUESTION_NOT_SELECTED);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("이미 답변했으면 409 이고 저장하지 않는다")
    void 이미_답변했으면_409() {
      givenSelectedAnsweringRound();
      givenUser(activeOb());
      when(answerPort.existsByQuestionIdAndMemberId(10L, USER_ID)).thenReturn(true);

      assertFailure(
          () -> sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT),
          SopmodamFailure.ALREADY_ANSWERED);
      verify(answerPort, never()).save(any());
    }

    @Test
    @DisplayName("회차 행을 잠근 뒤에 최종 질문을 읽고 답변을 저장한다")
    void 회차를_잠근_뒤_최종_질문을_읽는다() {
      givenSelectedAnsweringRound();
      givenUser(activeOb());
      when(answerPort.save(any())).thenReturn(savedAnswer(VALID_CONTENT));

      sopmodamService.createAnswer(USER_ID, ROUND_ID, VALID_CONTENT);

      InOrder order = inOrder(roundPort, questionPort, answerPort);
      order.verify(roundPort).findByIdForUpdate(ROUND_ID);
      order.verify(questionPort).findByIdAndRoundId(10L, ROUND_ID);
      order.verify(answerPort).save(any());
      verify(roundPort, never()).findById(ROUND_ID);
    }

    private void givenSelectedAnsweringRound() {
      SopmodamQuestion selectedQuestion = question(10L, "선정된 질문", 0);
      givenLockedRound(selected(answeringRound(), selectedQuestion));
      givenQuestionInRound(selectedQuestion);
    }

    private SopmodamAnswer savedAnswer(String content) {
      LocalDateTime writtenAt = TODAY.atTime(9, 0);
      return new SopmodamAnswer(10L, 10L, USER_ID, content, writtenAt, writtenAt);
    }
  }

  @Nested
  @DisplayName("답변 수정")
  class UpdateAnswer {

    private static final Long ANSWER_ID = 20L;
    private static final Long QUESTION_ID = 10L;
    private static final String VALID_CONTENT = "솝트에서 배운 협업 경험을 바탕으로 말씀드리겠습니다.";
    private static final String NEW_CONTENT = "수정된 답변입니다.";

    @Test
    @DisplayName("본인 답변을 답변 모집 기간에 유효한 내용으로 수정하면 저장한다")
    void 정상_수정() {
      givenAnswer(answeringRound(), USER_ID);
      SopmodamAnswer updated =
          new SopmodamAnswer(
              ANSWER_ID,
              QUESTION_ID,
              USER_ID,
              NEW_CONTENT,
              TODAY.minusDays(1).atTime(13, 0),
              TODAY.atTime(9, 0));
      when(answerPort.updateContent(ANSWER_ID, NEW_CONTENT)).thenReturn(updated);

      SopmodamAnswer result = sopmodamService.updateAnswer(USER_ID, ANSWER_ID, NEW_CONTENT);

      assertThat(result).isEqualTo(updated);
      verify(answerPort).updateContent(ANSWER_ID, NEW_CONTENT);
    }

    @Test
    @DisplayName("content 가 null 이면 답변을 조회하지 않고 400")
    void content가_null이면_400() {
      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, null),
          SopmodamFailure.ANSWER_TOO_LONG);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("content 가 501자 이상이면 400")
    void content가_500자_초과면_400() {
      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, "가".repeat(501)),
          SopmodamFailure.ANSWER_TOO_LONG);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("공백으로만 이루어진 content 는 400")
    void 공백만_이루어진_content는_400() {
      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, " ".repeat(100)),
          SopmodamFailure.ANSWER_BLANK);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("탭·줄바꿈으로만 이루어진 content 도 400")
    void 탭_줄바꿈만_이루어진_content는_400() {
      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, "\t\n\r"),
          SopmodamFailure.ANSWER_BLANK);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("답변이 없으면 404 이고 수정하지 않는다")
    void 답변이_없으면_404() {
      when(answerPort.findById(ANSWER_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_FOUND_ANSWER);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("본인의 답변이 아니면 403 이고 phase 검사로 넘어가지 않는다")
    void 본인_답변_아니면_403() {
      givenAnswer(answeringRound(), 999L);

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWER_OWNER);
      verifyNoInteractions(questionPort, roundPort);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("본인 답변이 아닌 경우 phase 가 ANSWERING 이 아니어도 403 이 먼저다")
    void 비소유자_투표기간_회차면_403이_먼저() {
      givenAnswer(votingRound(), 999L);

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWER_OWNER);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("투표 기간(VOTING)이면 400")
    void 투표_기간이면_400() {
      givenAnswer(votingRound(), USER_ID);

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("투표 시작 전(SCHEDULED)이면 400")
    void 투표_시작전이면_400() {
      givenAnswer(scheduledRound(), USER_ID);

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    @Test
    @DisplayName("공개 단계(REVEALED)면 400")
    void 공개_단계면_400() {
      givenAnswer(revealedRound(), USER_ID);

      assertFailure(
          () -> sopmodamService.updateAnswer(USER_ID, ANSWER_ID, VALID_CONTENT),
          SopmodamFailure.NOT_ANSWERING_PERIOD);
      verify(answerPort, never()).updateContent(anyLong(), anyString());
    }

    private void givenAnswer(SopmodamRound round, Long writerId) {
      SopmodamQuestion question = question(QUESTION_ID, "선정된 질문", 0);
      when(answerPort.findById(ANSWER_ID))
          .thenReturn(
              Optional.of(
                  new SopmodamAnswer(ANSWER_ID, QUESTION_ID, writerId, VALID_CONTENT, null, null)));
      when(questionPort.findById(QUESTION_ID)).thenReturn(Optional.of(question));
      givenRound(selected(round, question));
    }
  }

  @Nested
  @DisplayName("공개 답변 목록 조회")
  class GetAnswers {

    @Test
    @DisplayName("공개 전이면 400 이고 답변을 조회하지 않는다")
    void 공개_전이면_400() {
      givenRound(answeringRound());

      assertFailure(() -> sopmodamService.getAnswers(ROUND_ID), SopmodamFailure.NOT_REVEALED);
      verifyNoInteractions(answerPort, userPort);
    }

    @Test
    @DisplayName("답변 공개 마감 시각 정각부터 빈 결과이고 최종 질문 선정·답변·작성자를 조회하지 않는다")
    void 공개_마감이_지나면_빈_결과() {
      givenRound(revealEndingAt(revealedRound(), TODAY.atTime(9, 0)));

      assertThat(sopmodamService.getAnswers(ROUND_ID)).isEmpty();
      verifyNoInteractions(questionPort, answerPort, userPort);
      verify(roundPort, never()).selectQuestionIfAbsent(anyLong(), anyLong());
    }

    @Test
    @DisplayName("답변 공개 마감 직전이면 답변 목록을 돌려준다")
    void 공개_마감_직전이면_목록() {
      SopmodamQuestion selectedQuestion = question(10L, "선정된 질문", 0);
      givenRound(
          revealEndingAt(selected(revealedRound(), selectedQuestion), TODAY.atTime(9, 0, 1)));
      givenQuestionInRound(selectedQuestion);

      assertThat(sopmodamService.getAnswers(ROUND_ID)).isPresent();
    }

    @Test
    @DisplayName("질문의 isSelected 가 false 여도 회차에 저장된 질문 ID로 조회한다")
    void 회차_선정값_조회() {
      SopmodamQuestion selectedQuestion = question(10L, "선정된 질문", 0);
      givenRound(selected(revealedRound(), selectedQuestion));
      givenQuestionInRound(selectedQuestion);

      SopmodamAnswerList result = sopmodamService.getAnswers(ROUND_ID).orElseThrow();

      assertThat(result.question()).isEqualTo(selectedQuestion);
      assertThat(result.answers()).isEmpty();
      verify(questionPort, never()).findAllByRoundId(anyLong());
    }

    @Test
    @DisplayName("답변마다 작성자 정보를 붙인다")
    void 작성자_정보를_붙인다() {
      SopmodamQuestion selectedQuestion = question(10L, "선정된 질문", 0);
      givenRound(selected(revealedRound(), selectedQuestion));
      givenQuestionInRound(selectedQuestion);
      SopmodamAnswer first = new SopmodamAnswer(1L, 10L, 100L, "첫 답변", null, null);
      SopmodamAnswer second = new SopmodamAnswer(2L, 10L, 200L, "둘째 답변", null, null);
      when(answerPort.findAllByRoundId(ROUND_ID)).thenReturn(List.of(first, second));
      SopmodamWriter writer100 = new SopmodamWriter(100L, "김솝트", null, 37, "서버");
      SopmodamWriter writer200 = new SopmodamWriter(200L, "이솝트", "image", 35, "디자인");
      when(userPort.getWriters(List.of(100L, 200L)))
          .thenReturn(Map.of(100L, writer100, 200L, writer200));

      SopmodamAnswerList result = sopmodamService.getAnswers(ROUND_ID).orElseThrow();

      assertThat(result.roundId()).isEqualTo(ROUND_ID);
      assertThat(result.eventName()).isEqualTo("SOPT 첫 협업");
      assertThat(result.answers())
          .containsExactly(
              new SopmodamAnswerList.Item(first, writer100),
              new SopmodamAnswerList.Item(second, writer200));
    }
  }

  @Nested
  @DisplayName("내 답변 조회")
  class GetMyAnswer {

    @Test
    @DisplayName("회차가 없으면 404 이고 사용자를 조회하지 않는다")
    void 회차가_없으면_404() {
      when(roundPort.findById(ROUND_ID)).thenReturn(Optional.empty());

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID), SopmodamFailure.NOT_FOUND_ROUND);
      verifyNoInteractions(userPort, questionPort, answerPort);
    }

    @Test
    @DisplayName("활동 YB 는 403 이고 질문·답변을 조회하지 않는다")
    void 활동_YB는_403() {
      givenRound(answeringRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID), SopmodamFailure.ANSWER_NOT_ALLOWED);
      verifyNoInteractions(questionPort, answerPort);
    }

    @Test
    @DisplayName("회차 기수보다 뒤 기수인 사용자는 403")
    void 뒤_기수_사용자는_403() {
      givenRound(answeringRound());
      givenUser(laterGeneration());

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID), SopmodamFailure.ANSWER_NOT_ALLOWED);
    }

    @Test
    @DisplayName("활동 YB 가 투표 중 회차를 조회하면 미선정(400)보다 권한(403)이 먼저다")
    void 활동_YB_투표_중_회차는_403이_먼저() {
      givenRound(votingRound());
      givenUser(activeYb());

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID), SopmodamFailure.ANSWER_NOT_ALLOWED);
    }

    @Test
    @DisplayName("투표 중에는 400 이고 답변을 조회하지 않는다")
    void 투표_중이면_400() {
      givenRound(votingRound());
      givenUser(activeOb());

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID),
          SopmodamFailure.FINAL_QUESTION_NOT_DECIDED);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("투표가 끝났어도 최다 득표가 동률이고 어드민 지정이 없으면 400")
    void 최종_질문_미선정이면_400() {
      givenRound(answeringRound());
      givenUser(activeOb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, "질문 1", 5), question(2L, "질문 2", 5)));

      assertFailure(
          () -> sopmodamService.getMyAnswer(USER_ID, ROUND_ID),
          SopmodamFailure.FINAL_QUESTION_NOT_DECIDED);
      verifyNoInteractions(answerPort);
    }

    @Test
    @DisplayName("답변 모집 중이고 아직 작성하지 않았으면 answer 는 null, 수정할 수 있다")
    void 답변_모집_중_작성_전() {
      SopmodamRound round = answeringRound();
      SopmodamQuestion winner = question(2L, "질문 2", 5);
      when(roundPort.findById(ROUND_ID))
          .thenReturn(Optional.of(round), Optional.of(selected(round, winner)));
      givenUser(activeOb());
      when(questionPort.findAllByRoundId(ROUND_ID))
          .thenReturn(List.of(question(1L, "질문 1", 2), winner));
      when(roundPort.selectQuestionIfAbsent(ROUND_ID, 2L)).thenReturn(true);
      givenQuestionInRound(winner);

      SopmodamMyAnswer result = sopmodamService.getMyAnswer(USER_ID, ROUND_ID);

      assertThat(result.roundId()).isEqualTo(ROUND_ID);
      assertThat(result.question()).isEqualTo(winner);
      assertThat(result.answerEndAt()).isEqualTo(round.answerEndAt());
      assertThat(result.canEdit()).isTrue();
      assertThat(result.answer()).isNull();
    }

    @Test
    @DisplayName("답변 모집 중이고 이미 작성했으면 내 답변을 내려주고, 수정할 수 있다")
    void 답변_모집_중_작성_후() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 0);
      givenRound(selected(answeringRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(honorary());
      SopmodamAnswer answer =
          new SopmodamAnswer(
              10L,
              1L,
              USER_ID,
              "내용\n두 번째 줄",
              TODAY.minusDays(1).atTime(13, 2, 11),
              TODAY.atTime(9, 40));
      when(answerPort.findByRoundIdAndMemberId(ROUND_ID, USER_ID)).thenReturn(Optional.of(answer));

      SopmodamMyAnswer result = sopmodamService.getMyAnswer(USER_ID, ROUND_ID);

      assertThat(result.question()).isEqualTo(finalQuestion);
      assertThat(result.canEdit()).isTrue();
      assertThat(result.answer()).isEqualTo(answer);
    }

    @Test
    @DisplayName("답변 마감이 지나면 작성한 답변은 조회되지만 수정할 수 없다")
    void 답변_마감_후() {
      SopmodamQuestion finalQuestion = question(1L, "질문 1", 0);
      givenRound(selected(revealedRound(), finalQuestion));
      givenQuestionInRound(finalQuestion);
      givenUser(activeOb());
      when(answerPort.findByRoundIdAndMemberId(ROUND_ID, USER_ID))
          .thenReturn(Optional.of(new SopmodamAnswer(10L, 1L, USER_ID, "내용", null, null)));

      SopmodamMyAnswer result = sopmodamService.getMyAnswer(USER_ID, ROUND_ID);

      assertThat(result.canEdit()).isFalse();
      assertThat(result.answer().id()).isEqualTo(10L);
    }
  }

  private void givenRound(SopmodamRound round) {
    when(roundPort.findById(ROUND_ID)).thenReturn(Optional.of(round));
  }

  private void givenLockedRound(SopmodamRound round) {
    when(roundPort.findByIdForUpdate(ROUND_ID)).thenReturn(Optional.of(round));
  }

  private void givenCurrentRound(SopmodamRound round) {
    when(roundPort.findCurrent(any(LocalDateTime.class))).thenReturn(Optional.of(round));
  }

  private void givenUser(SopmodamUser user) {
    when(userPort.findUser(USER_ID)).thenReturn(Optional.of(user));
  }

  private void givenQuestions() {
    when(questionPort.findAllByRoundId(ROUND_ID))
        .thenReturn(List.of(question(1L, "질문 1", 0), question(2L, "질문 2", 0)));
  }

  private void givenQuestionInRound(SopmodamQuestion question) {
    when(questionPort.findByIdAndRoundId(question.id(), ROUND_ID))
        .thenReturn(Optional.of(question));
  }

  private static SopmodamRound scheduledRound() {
    return round(TODAY.plusDays(1), TODAY.plusDays(6), TODAY.plusDays(20));
  }

  private static SopmodamRound votingRound() {
    return round(TODAY.minusDays(1), TODAY.plusDays(5), TODAY.plusDays(20));
  }

  private static SopmodamRound answeringRound() {
    return round(TODAY.minusDays(10), TODAY.minusDays(1), TODAY.plusDays(10));
  }

  private static SopmodamRound revealedRound() {
    return round(TODAY.minusDays(30), TODAY.minusDays(20), TODAY.minusDays(1));
  }

  private static SopmodamRound round(LocalDate voteStart, LocalDate voteEnd, LocalDate answerEnd) {
    return new SopmodamRound(
        ROUND_ID,
        ROUND_GENERATION,
        "SOPT 첫 협업",
        voteStart.atStartOfDay(),
        voteEnd.atStartOfDay(),
        null,
        answerEnd.atStartOfDay(),
        null);
  }

  private static SopmodamRound selected(SopmodamRound round, SopmodamQuestion question) {
    return new SopmodamRound(
        round.id(),
        round.generation(),
        round.eventName(),
        round.voteStartAt(),
        round.voteEndAt(),
        question.id(),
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

  private static SopmodamQuestion question(Long id, String content, int voteCount) {
    return new SopmodamQuestion(id, ROUND_ID, content, false, voteCount);
  }

  private static SopmodamUser activeYb() {
    return user(ROUND_GENERATION, ROUND_GENERATION);
  }

  private static SopmodamUser activeOb() {
    return user(ROUND_GENERATION, ROUND_GENERATION - 2, ROUND_GENERATION);
  }

  private static SopmodamUser honorary() {
    return user(ROUND_GENERATION - 1, ROUND_GENERATION - 1);
  }

  private static SopmodamUser laterGeneration() {
    return user(ROUND_GENERATION + 1, ROUND_GENERATION + 1);
  }

  private static SopmodamUser user(int lastGeneration, int... soptGenerations) {
    List<SopmodamUser.Activity> activities =
        Arrays.stream(soptGenerations)
            .mapToObj(generation -> new SopmodamUser.Activity(generation, true))
            .toList();
    return new SopmodamUser(USER_ID, lastGeneration, activities);
  }
}
