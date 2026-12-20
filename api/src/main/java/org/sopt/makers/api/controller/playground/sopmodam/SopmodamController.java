package org.sopt.makers.api.controller.playground.sopmodam;

import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.CREATE_ANSWER;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_ANSWERS;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_CURRENT_CARD;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_MY_ANSWER;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_QUESTIONS;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.UPDATE_ANSWER;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.VOTE;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamAnswerListResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamAnswerRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamAnswerResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamCurrentCardResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamMyAnswerResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamQuestionListResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamVoteRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamVoteResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/sopmodam")
public class SopmodamController implements SopmodamApi {

  private final SopmodamService sopmodamService;

  @Override
  @GetMapping("/current")
  public ResponseEntity<BaseResponse<?>> getCurrentCard(@CurrentUserId Long userId) {
    return sopmodamService
        .getCurrentCard(userId)
        .map(
            card ->
                ResponseFactory.success(GET_CURRENT_CARD, SopmodamCurrentCardResponse.from(card)))
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  @Override
  @GetMapping("/rounds/{roundId}/questions")
  public ResponseEntity<BaseResponse<?>> getQuestions(
      @PathVariable Long roundId, @CurrentUserId Long userId) {
    return ResponseFactory.success(
        GET_QUESTIONS,
        SopmodamQuestionListResponse.from(sopmodamService.getQuestions(userId, roundId)));
  }

  @Override
  @GetMapping("/rounds/{roundId}/answers")
  public ResponseEntity<BaseResponse<?>> getAnswers(@PathVariable Long roundId) {
    return sopmodamService
        .getAnswers(roundId)
        .map(
            answers ->
                ResponseFactory.success(GET_ANSWERS, SopmodamAnswerListResponse.from(answers)))
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  @Override
  @PostMapping("/rounds/{roundId}/answers")
  public ResponseEntity<BaseResponse<?>> createAnswer(
      @PathVariable Long roundId,
      @CurrentUserId Long userId,
      @Valid @RequestBody SopmodamAnswerRequest request) {
    return ResponseFactory.success(
        CREATE_ANSWER,
        SopmodamAnswerResponse.from(
            sopmodamService.createAnswer(userId, roundId, request.content())));
  }

  @Override
  @PutMapping("/answers/{answerId}")
  public ResponseEntity<BaseResponse<?>> updateAnswer(
      @PathVariable Long answerId,
      @CurrentUserId Long userId,
      @Valid @RequestBody SopmodamAnswerRequest request) {
    return ResponseFactory.success(
        UPDATE_ANSWER,
        SopmodamAnswerResponse.from(
            sopmodamService.updateAnswer(userId, answerId, request.content())));
  }

  @Override
  @PostMapping("/rounds/{roundId}/votes")
  public ResponseEntity<BaseResponse<?>> vote(
      @PathVariable Long roundId,
      @CurrentUserId Long userId,
      @Valid @RequestBody SopmodamVoteRequest request) {
    sopmodamService.vote(userId, roundId, request.questionId());
    return ResponseFactory.success(VOTE, new SopmodamVoteResponse(roundId, request.questionId()));
  }

  @Override
  @GetMapping("/rounds/{roundId}/answers/me")
  public ResponseEntity<BaseResponse<?>> getMyAnswer(
      @PathVariable Long roundId, @CurrentUserId Long userId) {
    return ResponseFactory.success(
        GET_MY_ANSWER, SopmodamMyAnswerResponse.from(sopmodamService.getMyAnswer(userId, roundId)));
  }
}
