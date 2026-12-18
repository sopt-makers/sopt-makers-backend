package org.sopt.makers.api.controller.playground.sopmodam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamCardType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamCurrentCard;

public record SopmodamCurrentCardResponse(
    Long roundId,
    String eventName,
    SopmodamPhase phase,
    SopmodamCardType cardType,
    LocalDateTime voteEndAt,
    LocalDateTime answerEndAt,
    @JsonProperty("dDay") Integer dDay,
    SopmodamQuestionResponse selectedQuestion,
    boolean canVote,
    boolean hasVoted,
    boolean canAnswer,
    boolean hasAnswered,
    Long answerCount) {

  public static SopmodamCurrentCardResponse from(SopmodamCurrentCard card) {
    return new SopmodamCurrentCardResponse(
        card.roundId(),
        card.eventName(),
        card.phase(),
        card.cardType(),
        card.voteEndAt(),
        card.answerEndAt(),
        card.dDay(),
        SopmodamQuestionResponse.from(card.selectedQuestion()),
        card.canVote(),
        card.hasVoted(),
        card.canAnswer(),
        card.hasAnswered(),
        card.answerCount());
  }
}
