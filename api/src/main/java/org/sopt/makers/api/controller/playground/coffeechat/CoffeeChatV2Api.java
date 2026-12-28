package org.sopt.makers.api.controller.playground.coffeechat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "커피챗 V2 API", description = "커피챗 메인·요약 모달·제안 API")
@SecurityRequirement(name = "Authorization")
public interface CoffeeChatV2Api {

  @Operation(
      summary = "최근 후기 목록 조회",
      description =
          """
          최근 등록된 후기를 최대 6개 조회합니다.
          - part 는 작성자의 가장 최근 SOPT 활동 파트입니다. 메이커스 활동은 제외하며, SOPT 활동이 없으면 null 입니다.
          - soptActivities 는 전체 활동이며 최신 기수부터입니다.
          """)
  ResponseEntity<BaseResponse<?>> getRecentReviews();
}
