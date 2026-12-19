package org.sopt.makers.api.controller.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.sopt.makers.api.controller.internal.dto.InternalNotificationRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "[Internal] 알림", description = "알림 서버가 호출하는 인앱 알림 적재 API")
public interface InternalNotificationApi {

  @Operation(
      summary = "인앱 알림 등록",
      description =
          "알림 서버가 발송한 알림을 수신자별로 알림함에 적재한다. "
              + "이론적으로 공식 공지(OFFICIAL_NOTICE)는 noticeId를 함께 보내야 함. 다만, OFFICIAL_NOTICE 임에도 noticeId가 존재하지 않는 경우에 로직적으로 방어를 하진 않음. "
              + "이유는 이미 푸시 알림 발송은 진행된 상태이므로 우선 알림 행 자체는 존재하도록 함. 등록 하는 쪽에서 이를 방어하는 방향을 고려함.")
  ResponseEntity<BaseResponse<?>> registerNotification(
      @Valid InternalNotificationRequest.Register request);
}
