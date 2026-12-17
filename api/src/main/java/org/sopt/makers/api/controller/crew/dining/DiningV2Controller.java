package org.sopt.makers.api.controller.crew.dining;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.crew.dining.dto.query.GetAttendeesRequest;
import org.sopt.makers.api.controller.crew.dining.dto.query.GetDiningsRequest;
import org.sopt.makers.api.controller.crew.dining.dto.request.AddAttendeeRequest;
import org.sopt.makers.api.controller.crew.dining.dto.request.CreateAndUpdateDiningRequest;
import org.sopt.makers.api.controller.crew.dining.dto.request.CreateAndUpdateRoundRequest;
import org.sopt.makers.api.controller.crew.dining.dto.response.CreateDiningResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.CreateRoundResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetApprovedPayersResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetAttendanceResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetAttendeeManagementResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetAttendeesCsvResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetAttendeesResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetDiningDetailResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetDiningsResponse;
import org.sopt.makers.api.controller.crew.dining.dto.response.GetPayerRequestsResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.dining.service.DiningV2Service;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dining/v2")
@RequiredArgsConstructor
public class DiningV2Controller implements DiningV2Api {

  private final DiningV2Service diningV2Service;

  @Override
  @PostMapping
  public ResponseEntity<BaseResponse<CreateDiningResponse>> createDining(
      @Valid @RequestBody CreateAndUpdateDiningRequest requestBody, @CurrentUserId Long userId) {

    return ResponseFactory.typedSuccess(
        DiningSuccessCode.CREATED,
        CreateDiningResponse.from(diningV2Service.createDining(requestBody.toCommand(), userId)));
  }

  @Override
  @PutMapping("/{meetingId}")
  public ResponseEntity<BaseResponse<Void>> updateDining(
      @PathVariable Long meetingId,
      @Valid @RequestBody CreateAndUpdateDiningRequest requestBody,
      @CurrentUserId Long userId) {

    diningV2Service.updateDining(meetingId, requestBody.toCommand(), userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @DeleteMapping("/{meetingId}")
  public ResponseEntity<BaseResponse<Void>> deleteDining(
      @PathVariable Long meetingId, @CurrentUserId Long userId) {

    diningV2Service.deleteDining(meetingId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/end")
  public ResponseEntity<BaseResponse<Void>> endDining(
      @PathVariable Long meetingId, @CurrentUserId Long userId) {

    diningV2Service.endDining(meetingId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/rounds")
  public ResponseEntity<BaseResponse<CreateRoundResponse>> createRound(
      @PathVariable Long meetingId,
      @Valid @RequestBody CreateAndUpdateRoundRequest requestBody,
      @CurrentUserId Long userId) {

    return ResponseFactory.typedSuccess(
        DiningSuccessCode.CREATED,
        CreateRoundResponse.from(
            diningV2Service.createRound(meetingId, requestBody.toCommand(), userId)));
  }

  @Override
  @PutMapping("/{meetingId}/rounds/{roundId}")
  public ResponseEntity<BaseResponse<Void>> updateRound(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @Valid @RequestBody CreateAndUpdateRoundRequest requestBody,
      @CurrentUserId Long userId) {

    diningV2Service.updateRound(meetingId, roundId, requestBody.toCommand(), userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @DeleteMapping("/{meetingId}/rounds/{roundId}")
  public ResponseEntity<BaseResponse<Void>> deleteRound(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {

    diningV2Service.deleteRound(meetingId, roundId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/close")
  public ResponseEntity<BaseResponse<Void>> closeRound(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {

    diningV2Service.closeRound(meetingId, roundId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/attendance")
  public ResponseEntity<BaseResponse<Void>> applyAttendance(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    diningV2Service.applyAttendance(meetingId, roundId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.CREATED);
  }

  @Override
  @DeleteMapping("/{meetingId}/rounds/{roundId}/attendance")
  public ResponseEntity<BaseResponse<Void>> cancelAttendance(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    diningV2Service.cancelAttendance(meetingId, roundId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @GetMapping("/{meetingId}/rounds/{roundId}/attendance")
  public ResponseEntity<BaseResponse<GetAttendanceResponse>> getAttendance(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetAttendanceResponse.from(diningV2Service.getAttendance(meetingId, roundId, userId)));
  }

  @Override
  @GetMapping("/{meetingId}/rounds/{roundId}/attendees")
  public ResponseEntity<BaseResponse<GetAttendeeManagementResponse>> getAttendees(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @Valid @ModelAttribute GetAttendeesRequest queryCommand,
      @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetAttendeeManagementResponse.from(
            diningV2Service.getAttendees(meetingId, roundId, queryCommand.toQuery(), userId)));
  }

  @Override
  @GetMapping("/{meetingId}/rounds/{roundId}/attendees/csv")
  public ResponseEntity<BaseResponse<GetAttendeesCsvResponse>> getAttendeesCsv(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetAttendeesCsvResponse.from(diningV2Service.getAttendeesCsv(meetingId, roundId, userId)));
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/attendees")
  public ResponseEntity<BaseResponse<Void>> addAttendee(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @Valid @RequestBody AddAttendeeRequest requestBody,
      @CurrentUserId Long userId) {
    diningV2Service.addAttendee(meetingId, roundId, requestBody.userId(), userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.CREATED);
  }

  @Override
  @DeleteMapping("/{meetingId}/rounds/{roundId}/attendees/{attendeeUserId}")
  public ResponseEntity<BaseResponse<Void>> deleteAttendee(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @PathVariable Long attendeeUserId,
      @CurrentUserId Long userId) {
    diningV2Service.deleteAttendee(meetingId, roundId, attendeeUserId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @GetMapping("/{meetingId}/rounds/{roundId}/attendance/attendees")
  public ResponseEntity<BaseResponse<GetAttendeesResponse>> getAttendanceAttendees(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetAttendeesResponse.from(
            diningV2Service.getAttendanceAttendees(meetingId, roundId, userId)));
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/payer-requests")
  public ResponseEntity<BaseResponse<Void>> requestPayer(
      @PathVariable Long meetingId, @PathVariable Long roundId, @CurrentUserId Long userId) {
    diningV2Service.requestPayer(meetingId, roundId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.CREATED);
  }

  @Override
  @GetMapping("/{meetingId}/payer-requests")
  public ResponseEntity<BaseResponse<GetPayerRequestsResponse>> getPayerRequests(
      @PathVariable Long meetingId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetPayerRequestsResponse.from(diningV2Service.getPayerRequests(meetingId, userId)));
  }

  @Override
  @GetMapping("/{meetingId}/payers")
  public ResponseEntity<BaseResponse<GetApprovedPayersResponse>> getApprovedPayers(
      @PathVariable Long meetingId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetApprovedPayersResponse.from(diningV2Service.getApprovedPayers(meetingId, userId)));
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/payer-requests/{requesterUserId}/approve")
  public ResponseEntity<BaseResponse<Void>> approvePayer(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @PathVariable Long requesterUserId,
      @CurrentUserId Long userId) {
    diningV2Service.approvePayer(meetingId, roundId, requesterUserId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/payer-requests/{requesterUserId}/reject")
  public ResponseEntity<BaseResponse<Void>> rejectPayer(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @PathVariable Long requesterUserId,
      @CurrentUserId Long userId) {
    diningV2Service.rejectPayer(meetingId, roundId, requesterUserId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @PostMapping("/{meetingId}/rounds/{roundId}/payer-requests/{requesterUserId}/revoke")
  public ResponseEntity<BaseResponse<Void>> revokePayer(
      @PathVariable Long meetingId,
      @PathVariable Long roundId,
      @PathVariable Long requesterUserId,
      @CurrentUserId Long userId) {
    diningV2Service.revokePayer(meetingId, roundId, requesterUserId, userId);
    return ResponseFactory.typedSuccess(DiningSuccessCode.OK);
  }

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<GetDiningsResponse>> getDinings(
      @Valid @ModelAttribute GetDiningsRequest queryCommand, @CurrentUserId Long userId) {

    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetDiningsResponse.from(diningV2Service.getDinings(queryCommand.toQuery(), userId)));
  }

  @Override
  @GetMapping("/{meetingId}")
  public ResponseEntity<BaseResponse<GetDiningDetailResponse>> getDiningDetail(
      @PathVariable Long meetingId, @CurrentUserId Long userId) {

    return ResponseFactory.typedSuccess(
        DiningSuccessCode.OK,
        GetDiningDetailResponse.from(diningV2Service.getDiningDetail(meetingId, userId)));
  }
}
