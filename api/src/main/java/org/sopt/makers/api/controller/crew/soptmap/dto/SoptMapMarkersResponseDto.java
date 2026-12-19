package org.sopt.makers.api.controller.crew.soptmap.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.*;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "SoptMapMarkersResponseDto", description = "솝맵 지도 마커 조회 응답 Dto")
public record SoptMapMarkersResponseDto(
    @Schema(description = "좌표가 있는 장소의 마커 목록 (좌표 없는 장소는 제외, 없으면 빈 배열)", requiredMode = REQUIRED)
        List<SoptMapMarkerDto> markers) {

  public static SoptMapMarkersResponseDto of(List<SoptMapMarkerDto> markers) {
    return new SoptMapMarkersResponseDto(markers);
  }
}
