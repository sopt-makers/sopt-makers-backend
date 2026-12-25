package org.sopt.makers.api.controller.playground.sopmodam.dto;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamRoundSummary;

public record SopmodamRoundSummaryResponse(
    Long roundId,
    Integer generation,
    String eventName,
    SopmodamPhase phase,
    LocalDateTime voteStartAt,
    LocalDateTime voteEndAt,
    LocalDateTime answerEndAt,
    LocalDateTime revealEndAt) {

  public static SopmodamRoundSummaryResponse from(SopmodamRoundSummary summary) {
    SopmodamRound round = summary.round();
    return new SopmodamRoundSummaryResponse(
        round.id(),
        round.generation(),
        round.eventName(),
        summary.phase(),
        round.voteStartAt(),
        round.voteEndAt(),
        round.answerEndAt(),
        round.revealEndAt());
  }
}
