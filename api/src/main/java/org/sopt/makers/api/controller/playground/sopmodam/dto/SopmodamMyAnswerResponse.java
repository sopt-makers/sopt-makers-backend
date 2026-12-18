package org.sopt.makers.api.controller.playground.sopmodam.dto;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamMyAnswer;

public record SopmodamMyAnswerResponse(
    Long roundId,
    SopmodamQuestionResponse question,
    LocalDateTime answerEndAt,
    boolean canEdit,
    SopmodamAnswerResponse answer) {

  public static SopmodamMyAnswerResponse from(SopmodamMyAnswer myAnswer) {
    return new SopmodamMyAnswerResponse(
        myAnswer.roundId(),
        SopmodamQuestionResponse.from(myAnswer.question()),
        myAnswer.answerEndAt(),
        myAnswer.canEdit(),
        SopmodamAnswerResponse.from(myAnswer.answer()));
  }
}
