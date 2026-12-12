package org.sopt.makers.api.controller.playground.sopmodam.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamAnswerList;

public record SopmodamAnswerListResponse(
    Long roundId,
    String eventName,
    SopmodamQuestionResponse question,
    int answerCount,
    List<AnswerItemResponse> answers) {

  public static SopmodamAnswerListResponse from(SopmodamAnswerList list) {
    List<AnswerItemResponse> answers =
        list.answers().stream().map(AnswerItemResponse::from).toList();
    return new SopmodamAnswerListResponse(
        list.roundId(),
        list.eventName(),
        SopmodamQuestionResponse.from(list.question()),
        answers.size(),
        answers);
  }

  public record AnswerItemResponse(
      Long answerId,
      String content,
      LocalDateTime createdAt,
      LocalDateTime updatedAt,
      WriterResponse writer) {

    static AnswerItemResponse from(SopmodamAnswerList.Item item) {
      return new AnswerItemResponse(
          item.answer().id(),
          item.answer().content(),
          item.answer().createdAt(),
          item.answer().updatedAt(),
          WriterResponse.from(item.writer()));
    }
  }

  public record WriterResponse(
      Long memberId, String name, String profileImage, Integer generation, String part) {

    static WriterResponse from(SopmodamWriter writer) {
      if (writer == null) {
        return null;
      }
      return new WriterResponse(
          writer.memberId(),
          writer.name(),
          writer.profileImage(),
          writer.generation(),
          writer.part());
    }
  }
}
