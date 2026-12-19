package org.sopt.makers.api.controller.crew.soptmap;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.sopt.makers.api.controller.crew.soptmap.dto.CreateSoptMapResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.GetSoptMapsRequest;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapBodyRequest;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapDetailResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapEventResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapGiftResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapMarkersResponseDto;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapPageResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SubwayStationResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.ToggleSoptMapRecommendResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.soptmap.MapTag;
import org.sopt.makers.domain.crew.soptmap.SoptMapSortType;
import org.springframework.http.ResponseEntity;

@Tag(name = "CREW 솝맵", description = "CREW 솝맵 API")
public interface SoptMapApi {

  @Operation(summary = "솝맵 장소 등록")
  ResponseEntity<BaseResponse<CreateSoptMapResponse>> create(
      SoptMapBodyRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 장소 수정")
  ResponseEntity<BaseResponse<CreateSoptMapResponse>> update(
      Long soptMapId, SoptMapBodyRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 장소 삭제")
  ResponseEntity<BaseResponse<Void>> delete(Long soptMapId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "지하철역 검색")
  ResponseEntity<BaseResponse<SubwayStationResponse.ListResponse>> searchSubwayStations(
      String keyword);

  @Operation(summary = "솝맵 목록 조회")
  ResponseEntity<BaseResponse<SoptMapPageResponse>> getSoptMaps(
      GetSoptMapsRequest request, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 상세 조회")
  ResponseEntity<BaseResponse<SoptMapDetailResponse>> getSoptMap(
      Long soptMapId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 추천 토글")
  ResponseEntity<BaseResponse<ToggleSoptMapRecommendResponse>> toggleRecommend(
      Long soptMapId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 이벤트 당첨 여부 확인")
  ResponseEntity<BaseResponse<SoptMapEventResponse>> checkEvent(
      Long soptMapId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 이벤트 선물 조회")
  ResponseEntity<BaseResponse<SoptMapGiftResponse>> getGift(
      Long soptMapId, @Parameter(hidden = true) Long userId);

  @Operation(summary = "솝맵 지도 마커 조회", description = "order는 좌표 없는 장소도 포함한 전체 목록의 0부터 시작하는 순번입니다.")
  ResponseEntity<BaseResponse<SoptMapMarkersResponseDto>> markers(
      List<MapTag> categories, SoptMapSortType sortType, String stationKeyword);
}
