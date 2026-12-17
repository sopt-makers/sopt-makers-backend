package org.sopt.makers.api.controller.admin.alarm;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.admin.alarm.dto.AdminAlarmRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

@Tag(name = "Admin Alarm", description = "어드민 알림 관련 API")
public interface AdminAlarmApi {

  @Operation(summary = "알림 즉시 발송")
  ResponseEntity<BaseResponse<?>> sendInstantAlarm(AdminAlarmRequest.InstantSendRequest request);

  @Operation(summary = "알림 예약 발송")
  ResponseEntity<BaseResponse<?>> sendScheduleAlarm(AdminAlarmRequest.ScheduleSendRequest request);

  @Operation(summary = "알림 목록 조회")
  ResponseEntity<BaseResponse<?>> getAlarms(
      Integer generation, AlarmStatus status, Pageable pageable);

  @Operation(summary = "알림 상세 조회")
  ResponseEntity<BaseResponse<?>> getAlarm(long alarmId);

  @Operation(summary = "알림 삭제")
  ResponseEntity<BaseResponse<?>> deleteAlarm(long alarmId);

  @Operation(summary = "예약 알림 상태 업데이트")
  ResponseEntity<BaseResponse<?>> updateAlarmStatus(
      long alarmId, AdminAlarmRequest.ScheduleStatusUpdateRequest request);

  @Operation(
      summary = "예약 알림 발송 실패 기록",
      description =
          "push가 예약 발송이 아무에게도 나가지 않았을 때 부른다(본문 없음, 인증 없음). 예약 시각이 지났고 성공 콜백을 받지 않은 예약 발송(리마인드"
              + " 제외)만 받는다. 리마인드가 나간 공지의 첫 발송도 거절한다. 이미 FAILED면 그대로 성공이다.",
      responses = {
        @ApiResponse(responseCode = "204", description = "알림 상태 업데이트가 완료되었습니다"),
        @ApiResponse(
            responseCode = "400",
            description = "예약 시각이 지났고 발송 완료되지 않은 예약 알림만 실패로 바꿀 수 있습니다."),
        @ApiResponse(responseCode = "404", description = "알림이 존재하지 않습니다")
      })
  ResponseEntity<BaseResponse<?>> markAlarmFailed(long alarmId);
}
