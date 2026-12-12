package org.sopt.makers.api.controller.playground.sopmodam.dto;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;

public record SopmodamAnswerResponse(
    Long answerId, String content, LocalDateTime createdAt, LocalDateTime updatedAt) {

  public static SopmodamAnswerResponse from(SopmodamAnswer answer) {
    if (answer == null) {
      return null;
    }
    return new SopmodamAnswerResponse(
        answer.id(), answer.content(), answer.createdAt(), answer.updatedAt());
  }
}
