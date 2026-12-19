package org.sopt.makers.api.controller.crew.meeting;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.crew.meeting.dto.ApplyMeetingRequest;
import org.sopt.makers.api.controller.crew.meeting.dto.ApplyMeetingResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.CreateMeetingRequest;
import org.sopt.makers.api.controller.crew.meeting.dto.CreateMeetingResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.GetMeetingsRequest;
import org.sopt.makers.api.controller.crew.meeting.dto.JoinedMeetingPageResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingApplicantListResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingApplyResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingDetailResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingPartMembersResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingParticipantListResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.MeetingSummaryPageResponse;
import org.sopt.makers.api.controller.crew.meeting.dto.UpdateApplyStatusRequest;
import org.sopt.makers.api.controller.crew.meeting.dto.UpdateMeetingRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "CREW 모임", description = "CREW 모임 API")
public interface MeetingApi {

  @Operation(summary = "모임 생성")
  ResponseEntity<BaseResponse<CreateMeetingResponse>> createMeeting(
      CreateMeetingRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 수정")
  ResponseEntity<BaseResponse<MeetingDetailResponse>> updateMeeting(
      Long meetingId, UpdateMeetingRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 삭제")
  ResponseEntity<BaseResponse<Void>> deleteMeeting(
      Long meetingId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "일반 모임 신청")
  ResponseEntity<BaseResponse<ApplyMeetingResponse>> applyGeneralMeeting(
      ApplyMeetingRequest request,
      @Parameter(description = "Cloudflare Turnstile 토큰 (action=apply)", required = true)
          String token,
      @Parameter(hidden = true) Long userId);

  @Operation(summary = "행사 모임 신청")
  ResponseEntity<BaseResponse<ApplyMeetingResponse>> applyEventMeeting(
      ApplyMeetingRequest request,
      @Parameter(description = "Cloudflare Turnstile 토큰 (action=apply)", required = true)
          String token,
      @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 신청 취소")
  ResponseEntity<BaseResponse<Void>> cancelApply(
      Long meetingId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 신청 상태 변경")
  ResponseEntity<BaseResponse<MeetingApplyResponse>> updateApplyStatus(
      Long meetingId, UpdateApplyStatusRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 상세 조회")
  ResponseEntity<BaseResponse<MeetingDetailResponse>> getMeeting(
      Long meetingId, @Parameter(hidden = true) Long userId);

  @Operation(
      summary = "모임 목록 조회",
      description =
          "카테고리·상태·키워드·파트는 같은 조건 내 OR, 조건 간 AND로 적용합니다. isOnlyActiveGeneration=true는 현재 기수 전용 모임만 조회합니다.")
  ResponseEntity<BaseResponse<MeetingSummaryPageResponse>> getMeetings(
      @org.springdoc.core.annotations.ParameterObject GetMeetingsRequest request);

  @Operation(summary = "내가 만든 모임 목록 조회")
  ResponseEntity<BaseResponse<MeetingSummaryPageResponse>> getMyMeetings(
      GetMeetingsRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "내가 속한 모임 목록 조회")
  ResponseEntity<BaseResponse<JoinedMeetingPageResponse>> getJoinedMeetings(
      GetMeetingsRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 지원자 목록 조회")
  ResponseEntity<BaseResponse<MeetingApplicantListResponse>> getMeetingApplicants(
      Long meetingId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 참여자 목록 조회")
  ResponseEntity<BaseResponse<MeetingParticipantListResponse>> getMeetingParticipants(
      Long meetingId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "모임 내 같은 파트/기수 멤버 리스트 조회")
  ResponseEntity<BaseResponse<MeetingPartMembersResponse>> getMeetingPartMembers(
      Long meetingId, @Parameter(hidden = true) Long userId);
}
