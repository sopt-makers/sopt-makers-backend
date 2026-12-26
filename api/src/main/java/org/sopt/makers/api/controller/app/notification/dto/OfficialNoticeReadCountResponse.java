package org.sopt.makers.api.controller.app.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record OfficialNoticeReadCountResponse(
    @Schema(description = "공지를 확인한 멤버 수. 알림 기록이나 확인한 멤버가 없으면 0", example = "4") long readCount) {}
