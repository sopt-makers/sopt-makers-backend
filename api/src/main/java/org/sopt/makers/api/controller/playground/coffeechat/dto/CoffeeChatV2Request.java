package org.sopt.makers.api.controller.playground.coffeechat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CoffeeChatV2Request(
    @Schema(description = "커피챗을 연 회원 ID", example = "123") @NotNull(message = "수신자 정보는 필수 입력 값입니다.")
        Long receiverId,
    @Schema(description = "회신 받을 연락처 (하이픈 제외)", example = "01012341234")
        @NotBlank(message = "발신자 전화번호는 필수 입력 값입니다.")
        @Pattern(
            regexp = "^(010|015)\\d{8}$",
            message = "잘못된 전화번호 형식입니다. '-'을 제외한 11자의 번호를 입력해주세요.")
        String senderPhone,
    @Schema(
            description = "고른 칩의 code. 상세 조회의 topicChipList 에 있는 값만 가능",
            example = "[\"PORTFOLIO_FEEDBACK\"]",
            nullable = true)
        List<String> chipCodeList,
    @Schema(description = "제안 메시지", nullable = true)
        @Size(max = 500, message = "본문은 500자를 초과할 수 없습니다.")
        String content) {}
