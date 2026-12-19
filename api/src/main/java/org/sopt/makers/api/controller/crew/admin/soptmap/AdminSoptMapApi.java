package org.sopt.makers.api.controller.crew.admin.soptmap;

import io.swagger.v3.oas.annotations.Operation;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapCommandFacade;
import org.springframework.http.ResponseEntity;

public interface AdminSoptMapApi {
  @Operation(summary = "주소가 있는 솝맵의 누락 좌표 보완")
  ResponseEntity<BaseResponse<SoptMapCommandFacade.BackfillResult>> backfill(
      long afterId, int limit);
}
