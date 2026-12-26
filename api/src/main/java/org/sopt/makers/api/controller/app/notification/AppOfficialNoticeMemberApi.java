package org.sopt.makers.api.controller.app.notification;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.app.notification.dto.OfficialNoticeMembersResponse;
import org.sopt.makers.api.controller.app.notification.dto.OfficialNoticeReadCountResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "알림", description = "앱 인앱 알림함 API")
public interface AppOfficialNoticeMemberApi {

  @Operation(
      summary = "공식 공지의 읽음 및 안 읽음 멤버 조회",
      description =
          "공식 공지 알림 기록을 기준으로 리마인드가 여러 건이어도 유저당 한 번 집계한다. " + "각 목록은 본인, 한글 이름, 그 외 이름 순으로 정렬한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "공식 공지 확인 멤버 조회에 성공했습니다."),
    @ApiResponse(responseCode = "400", description = "noticeId가 정수 형식이 아닙니다.", content = @Content),
    @ApiResponse(
        responseCode = "404",
        description = "해당 공지의 공식 공지 알림 기록이 없습니다.",
        content = @Content)
  })
  ResponseEntity<BaseResponse<OfficialNoticeMembersResponse>> getMembers(
      @Parameter(hidden = true) Long userId,
      @Parameter(description = "알림 목록의 공식 공지 아이디 (notificationId와 다른 값)", example = "4242")
          Long noticeId);

  @Operation(
      summary = "공식 공지를 확인한 멤버 수 조회",
      description =
          "프로필이나 멤버 목록 없이 확인 인원수만 조회한다. "
              + "리마인드가 여러 건이어도 한 번이라도 확인한 유저는 한 명으로 집계한다. "
              + "알림 기록이나 확인한 멤버가 없으면 0을 반환한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "공식 공지 확인 인원수 조회에 성공했습니다."),
    @ApiResponse(responseCode = "400", description = "noticeId가 정수 형식이 아닙니다.", content = @Content)
  })
  ResponseEntity<BaseResponse<OfficialNoticeReadCountResponse>> getReadCount(
      @Parameter(description = "알림 목록의 공식 공지 아이디 (notificationId와 다른 값)", example = "4242")
          Long noticeId);
}
