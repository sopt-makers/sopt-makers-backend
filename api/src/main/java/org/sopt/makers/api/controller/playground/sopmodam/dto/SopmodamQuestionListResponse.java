package org.sopt.makers.api.controller.playground.sopmodam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamQuestionList;

public record SopmodamQuestionListResponse(
    Long roundId,
    String eventName,
    LocalDateTime voteEndAt,
    @JsonProperty("dDay") Integer dDay,
    boolean canVote,
    boolean hasVoted,
    Long myVoteQuestionId,
    List<SopmodamQuestionResponse> questions) {

  public static SopmodamQuestionListResponse from(SopmodamQuestionList list) {
    return new SopmodamQuestionListResponse(
        list.roundId(),
        list.eventName(),
        list.voteEndAt(),
        list.dDay(),
        list.canVote(),
        list.hasVoted(),
        list.myVoteQuestionId(),
        list.questions().stream().map(SopmodamQuestionResponse::from).toList());
  }
}
