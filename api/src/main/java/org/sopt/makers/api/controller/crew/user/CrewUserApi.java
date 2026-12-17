package org.sopt.makers.api.controller.crew.user;

import io.swagger.v3.oas.annotations.*;
import java.util.List;
import org.sopt.makers.api.controller.crew.user.dto.CrewUserResponse.*;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

public interface CrewUserApi {
  @Operation(summary = "크루 내 프로필 조회")
  ResponseEntity<BaseResponse<Profile>> profile(@Parameter(hidden = true) Long userId);

  @Operation(summary = "크루 전체 사용자 조회")
  ResponseEntity<BaseResponse<List<DirectoryEntry>>> directory();

  @Operation(summary = "내 모임 신청 내역 조회")
  ResponseEntity<BaseResponse<Applications>> applied(@Parameter(hidden = true) Long userId);

  @Operation(summary = "추천 모임 조회", description = "meetingIds 생략 시 모집 중인 모임을 조회합니다. 회식은 제외합니다.")
  ResponseEntity<BaseResponse<Recommendations>> recommend(List<Long> meetingIds);
}
