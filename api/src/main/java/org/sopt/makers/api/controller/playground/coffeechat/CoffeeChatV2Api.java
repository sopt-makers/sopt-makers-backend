package org.sopt.makers.api.controller.playground.coffeechat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatDetailsV2Request;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "커피챗 API v2", description = "커피챗과 관련된 API v2")
@SecurityRequirement(name = "Authorization")
public interface CoffeeChatV2Api {

  @Operation(summary = "커피챗 정보 등록 (v2 - 커리어 목록 포함)")
  ResponseEntity<BaseResponse<?>> createCoffeeChatDetails(
      Long userId, CoffeeChatDetailsV2Request request);

  @Operation(summary = "커피챗 정보 수정 (v2 - 커리어 목록 포함)")
  ResponseEntity<BaseResponse<?>> updateCoffeeChatDetails(
      Long userId, CoffeeChatDetailsV2Request request);
}
