package org.sopt.makers.api.controller.playground.sopmodam;

import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.ADD_QUESTION;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.CREATE_ROUND;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.DELETE_QUESTION;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_ANSWERS;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_ROUND;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.GET_ROUNDS;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.SELECT_QUESTION;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.UPDATE_QUESTION;
import static org.sopt.makers.api.controller.playground.sopmodam.SopmodamSuccessCode.UPDATE_ROUND;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.security.AdminKeyValidator;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamAnswerListResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamQuestionRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundCreateRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundDetailResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundSummaryResponse;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamRoundUpdateRequest;
import org.sopt.makers.api.controller.playground.sopmodam.dto.SopmodamSelectQuestionRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamNotificationTargetType;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamAdminService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// admin-key 헤더가 없을 때도 400 이 아닌 403 을 주도록 required = false 로 받고 AdminKeyValidator 가 검증한다
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/sopmodam")
public class SopmodamAdminController implements SopmodamAdminApi {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");
  private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

  private final SopmodamAdminService sopmodamAdminService;
  private final AdminKeyValidator adminKeyValidator;
  private final Clock clock;

  @Override
  @PostMapping("/rounds")
  public ResponseEntity<BaseResponse<?>> createRound(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @Valid @RequestBody SopmodamRoundCreateRequest request) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        CREATE_ROUND,
        SopmodamRoundDetailResponse.from(
            sopmodamAdminService.createRound(request.toCommand(), request.questions())));
  }

  @Override
  @GetMapping("/rounds")
  public ResponseEntity<BaseResponse<?>> getRounds(
      @RequestHeader(value = "admin-key", required = false) String adminKey) {
    adminKeyValidator.validate(adminKey);
    List<SopmodamRoundSummaryResponse> rounds =
        sopmodamAdminService.getRounds().stream().map(SopmodamRoundSummaryResponse::from).toList();
    return ResponseFactory.success(GET_ROUNDS, rounds);
  }

  @Override
  @GetMapping("/rounds/{roundId}")
  public ResponseEntity<BaseResponse<?>> getRound(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        GET_ROUND, SopmodamRoundDetailResponse.from(sopmodamAdminService.getRound(roundId)));
  }

  @Override
  @PutMapping("/rounds/{roundId}/selected-question")
  public ResponseEntity<BaseResponse<?>> selectQuestion(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId,
      @Valid @RequestBody SopmodamSelectQuestionRequest request) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        SELECT_QUESTION,
        SopmodamRoundDetailResponse.from(
            sopmodamAdminService.selectQuestion(roundId, request.questionId())));
  }

  @Override
  @GetMapping("/rounds/{roundId}/answers")
  public ResponseEntity<BaseResponse<?>> getAnswers(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        GET_ANSWERS, SopmodamAnswerListResponse.from(sopmodamAdminService.getAnswers(roundId)));
  }

  @Override
  @GetMapping("/rounds/{roundId}/notification-targets")
  public ResponseEntity<String> getNotificationTargets(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId,
      @RequestParam("type") SopmodamNotificationTargetType type) {
    adminKeyValidator.validate(adminKey);
    List<Long> userIds = sopmodamAdminService.getNotificationTargetIds(roundId, type);
    String fileName =
        SopmodamNotificationTargetCsv.toFileName(
            roundId, type, LocalDateTime.now(clock.withZone(KST)));
    return ResponseEntity.ok()
        .contentType(TEXT_CSV)
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(fileName).build().toString())
        .body(SopmodamNotificationTargetCsv.toCsv(userIds));
  }

  @Override
  @PutMapping("/rounds/{roundId}")
  public ResponseEntity<BaseResponse<?>> updateRound(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId,
      @Valid @RequestBody SopmodamRoundUpdateRequest request) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        UPDATE_ROUND,
        SopmodamRoundDetailResponse.from(
            sopmodamAdminService.updateRound(roundId, request.toCommand())));
  }

  @Override
  @PostMapping("/rounds/{roundId}/questions")
  public ResponseEntity<BaseResponse<?>> addQuestion(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long roundId,
      @Valid @RequestBody SopmodamQuestionRequest request) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        ADD_QUESTION,
        SopmodamRoundDetailResponse.from(
            sopmodamAdminService.addQuestion(roundId, request.content())));
  }

  @Override
  @PutMapping("/questions/{questionId}")
  public ResponseEntity<BaseResponse<?>> updateQuestion(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long questionId,
      @Valid @RequestBody SopmodamQuestionRequest request) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        UPDATE_QUESTION,
        SopmodamRoundDetailResponse.from(
            sopmodamAdminService.updateQuestion(questionId, request.content())));
  }

  @Override
  @DeleteMapping("/questions/{questionId}")
  public ResponseEntity<BaseResponse<?>> deleteQuestion(
      @RequestHeader(value = "admin-key", required = false) String adminKey,
      @PathVariable Long questionId) {
    adminKeyValidator.validate(adminKey);
    return ResponseFactory.success(
        DELETE_QUESTION,
        SopmodamRoundDetailResponse.from(sopmodamAdminService.deleteQuestion(questionId)));
  }
}
