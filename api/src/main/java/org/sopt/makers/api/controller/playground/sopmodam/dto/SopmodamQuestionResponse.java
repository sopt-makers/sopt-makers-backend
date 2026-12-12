package org.sopt.makers.api.controller.playground.sopmodam.dto;

import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;

public record SopmodamQuestionResponse(Long questionId, String content) {

  public static SopmodamQuestionResponse from(SopmodamQuestion question) {
    return question == null
        ? null
        : new SopmodamQuestionResponse(question.id(), question.content());
  }
}
