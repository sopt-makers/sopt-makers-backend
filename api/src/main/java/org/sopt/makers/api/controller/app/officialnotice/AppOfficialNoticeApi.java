package org.sopt.makers.api.controller.app.officialnotice;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.app.officialnotice.dto.AppOfficialNoticeResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "앱 공식 공지", description = "앱 공식 공지 API")
public interface AppOfficialNoticeApi {

  @Operation(
      summary = "공지 상세 조회",
      description = "알림함에서 noticeId가 있는 항목을 눌렀을 때 호출한다. 받은 사람만 볼 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "공지 상세 조회 성공"),
    @ApiResponse(
        responseCode = "404",
        description = "공지가 없거나, 삭제됐거나, 볼 수 없는 공지",
        content = @Content)
  })
  ResponseEntity<BaseResponse<AppOfficialNoticeResponse>> getNotice(
      @Parameter(hidden = true) Long userId, long noticeId);
}
