package org.sopt.makers.api.controller.playground.sopmodam.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamRoundDetail;

public record SopmodamRoundDetailResponse(
    Long roundId,
    Integer generation,
    String eventName,
    SopmodamPhase phase,
    LocalDateTime voteStartAt,
    LocalDateTime voteEndAt,
    LocalDateTime answerEndAt,
    LocalDateTime revealEndAt,
    int totalVoteCount,
    long answerCount,
    boolean needsSelection,
    List<QuestionResultResponse> questions) {

  public static SopmodamRoundDetailResponse from(SopmodamRoundDetail detail) {
    SopmodamRound round = detail.round();
    return new SopmodamRoundDetailResponse(
        round.id(),
        round.generation(),
        round.eventName(),
        detail.phase(),
        round.voteStartAt(),
        round.voteEndAt(),
        round.answerEndAt(),
        round.revealEndAt(),
        detail.totalVoteCount(),
        detail.answerCount(),
        detail.needsSelection(),
        detail.questions().stream()
            .map(question -> QuestionResultResponse.of(question, round.selectedQuestionId()))
            .toList());
  }

  public record QuestionResultResponse(
      Long questionId, String content, int voteCount, boolean isSelected) {

    static QuestionResultResponse of(SopmodamQuestion question, Long selectedQuestionId) {
      return new QuestionResultResponse(
          question.id(),
          question.content(),
          question.voteCount(),
          question.id().equals(selectedQuestionId));
    }
  }
}
