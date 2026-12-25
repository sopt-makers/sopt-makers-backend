package org.sopt.makers.domain.playground.sopmodam.service;

import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.INVALID_REVEAL_END_AT;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.INVALID_SCHEDULE_ORDER;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_ANSWERED_TARGET_OUT_OF_PERIOD;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_ANSWERING_PERIOD;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_VOTED_TARGET_OUT_OF_PERIOD;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.QUESTION_NOT_EDITABLE;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.VOTE_END_AT_LOCKED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.VOTE_START_AT_LOCKED;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamNotificationTargetType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.springframework.stereotype.Component;

@Component
public class SopmodamRoundPolicy {

  public void validateScheduleOrder(
      LocalDateTime voteStartAt, LocalDateTime voteEndAt, LocalDateTime answerEndAt) {
    if (!voteStartAt.isBefore(voteEndAt) || !voteEndAt.isBefore(answerEndAt)) {
      throw new SopmodamException(INVALID_SCHEDULE_ORDER);
    }
  }

  public void validateRevealEnd(LocalDateTime answerEndAt, LocalDateTime revealEndAt) {
    if (revealEndAt != null && !answerEndAt.isBefore(revealEndAt)) {
      throw new SopmodamException(INVALID_REVEAL_END_AT);
    }
  }

  public void validateAnsweringPhase(SopmodamRound round, LocalDateTime now) {
    if (round.phaseAt(now) != SopmodamPhase.ANSWERING) {
      throw new SopmodamException(NOT_ANSWERING_PERIOD);
    }
  }

  // 이미 지난 일정 지점은 바꿀 수 없다. 진행 단계는 수정 전 회차 일정으로 판단한다
  public void validateScheduleChange(
      SopmodamRound round, LocalDateTime voteStartAt, LocalDateTime voteEndAt, LocalDateTime now) {
    SopmodamPhase phase = round.phaseAt(now);
    if (phase != SopmodamPhase.SCHEDULED && !round.voteStartAt().isEqual(voteStartAt)) {
      throw new SopmodamException(VOTE_START_AT_LOCKED);
    }
    if (phase.isVoteEnded() && !round.voteEndAt().isEqual(voteEndAt)) {
      throw new SopmodamException(VOTE_END_AT_LOCKED);
    }
  }

  public void validateQuestionEditable(SopmodamRound round, LocalDateTime now) {
    if (round.phaseAt(now) != SopmodamPhase.SCHEDULED) {
      throw new SopmodamException(QUESTION_NOT_EDITABLE);
    }
  }

  public void validateNotificationTargetPhase(
      SopmodamRound round, SopmodamNotificationTargetType type, LocalDateTime now) {
    SopmodamPhase phase = round.phaseAt(now);
    if (type == SopmodamNotificationTargetType.NOT_VOTED && phase != SopmodamPhase.VOTING) {
      throw new SopmodamException(NOT_VOTED_TARGET_OUT_OF_PERIOD);
    }
    if (type == SopmodamNotificationTargetType.NOT_ANSWERED && phase != SopmodamPhase.ANSWERING) {
      throw new SopmodamException(NOT_ANSWERED_TARGET_OUT_OF_PERIOD);
    }
  }
}
