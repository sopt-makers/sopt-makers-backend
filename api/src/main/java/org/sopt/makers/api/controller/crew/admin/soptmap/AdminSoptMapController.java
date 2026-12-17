package org.sopt.makers.api.controller.crew.admin.soptmap;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapCommandFacade;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdminSoptMapController implements AdminSoptMapApi {
  private final SoptMapCommandFacade commands;

  @Override
  @PostMapping("/api/v1/admin/crew/soptmap/locations/backfill")
  public ResponseEntity<BaseResponse<SoptMapCommandFacade.BackfillResult>> backfill(
      @RequestParam(defaultValue = "0") long afterId,
      @RequestParam(defaultValue = "50") int limit) {
    return ResponseFactory.typedSuccess(
        SoptMapSuccessCode.UPDATE_SOPT_MAP, commands.backfill(afterId, limit));
  }
}
