package org.sopt.makers.api.controller.crew.meeting;

import io.swagger.v3.oas.annotations.*;
import java.util.Map;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

public interface MeetingFileApi {
  record ApplicantsCsv(String url) {}

  record CrewUploadForm(String url, Map<String, String> fields) {}

  @Operation(summary = "개설자용 신청자 CSV", description = "전체 신청 상태와 유형을 포함하며 다운로드 URL은 10분간 유효합니다.")
  ResponseEntity<BaseResponse<ApplicantsCsv>> csv(
      Long meetingId,
      @Parameter(description = "신청 시각 기준 asc 또는 desc. 기존 status와 type 쿼리는 결과를 제한하지 않습니다.")
          String order,
      @Parameter(hidden = true) Long userId);

  @Operation(summary = "크루 이미지 업로드용 S3 POST 폼 발급")
  ResponseEntity<BaseResponse<CrewUploadForm>> upload(String contentType);
}
