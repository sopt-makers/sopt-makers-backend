package org.sopt.makers.api.controller.playground.sopmodam.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamRoundCommand;

public record SopmodamRoundUpdateRequest(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "회차 기수. 사용자 유형(활동 YB·OB, 명예기수)을 나누는 기준",
            example = "39")
        @NotNull(message = "필요한 값이 없습니다")
        @Positive(message = "기수는 양수여야 합니다.")
        Integer generation,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "회차 주제. 앞뒤 공백은 제거하고 저장",
            example = "SOPT 첫 협업")
        @NotBlank(message = "필요한 값이 없습니다")
        @Size(max = 255, message = "회차 주제는 255자 이하로 입력해야 합니다.")
        String eventName,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "투표 시작 시각 (KST). 투표가 시작된 뒤에는 바꿀 수 없음",
            example = "2026-10-10T00:00:00")
        @NotNull(message = "필요한 값이 없습니다")
        LocalDateTime voteStartAt,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "투표 마감 시각 (KST). 투표가 끝난 뒤에는 바꿀 수 없음",
            example = "2026-10-15T00:00:00")
        @NotNull(message = "필요한 값이 없습니다")
        LocalDateTime voteEndAt,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "답변 모집 마감 시각이자 공개 시작 시각 (KST)",
            example = "2026-11-05T00:00:00")
        @NotNull(message = "필요한 값이 없습니다")
        LocalDateTime answerEndAt,
    @Schema(
            description =
                "답변 공개 마감 시각 (KST). 선택. 비우면 공개 마감 없음. answerEndAt 보다 늦어야 함. 보내지 않으면 지워짐(전체 덮어쓰기)",
            example = "2026-11-20T00:00:00")
        LocalDateTime revealEndAt) {

  public SopmodamRoundUpdateRequest {
    eventName = eventName == null ? null : eventName.strip();
  }

  public SopmodamRoundCommand toCommand() {
    return new SopmodamRoundCommand(
        generation, eventName, voteStartAt, voteEndAt, answerEndAt, revealEndAt);
  }
}
