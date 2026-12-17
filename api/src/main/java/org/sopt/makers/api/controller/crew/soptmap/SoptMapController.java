package org.sopt.makers.api.controller.crew.soptmap;

import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.CHECK_SOPT_MAP_EVENT;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.CREATE_SOPT_MAP;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.DELETE_SOPT_MAP;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.GET_SOPT_MAP;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.GET_SOPT_MAPS;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.GET_SOPT_MAP_GIFT;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.SEARCH_SUBWAY_STATION;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.TOGGLE_SOPT_MAP_RECOMMEND;
import static org.sopt.makers.api.controller.crew.soptmap.SoptMapSuccessCode.UPDATE_SOPT_MAP;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.crew.soptmap.dto.CreateSoptMapResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.GetSoptMapsRequest;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapBodyRequest;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapDetailResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapEventResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapGiftResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapMarkerDto;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapMarkersResponseDto;
import org.sopt.makers.api.controller.crew.soptmap.dto.SoptMapPageResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.SubwayStationResponse;
import org.sopt.makers.api.controller.crew.soptmap.dto.ToggleSoptMapRecommendResponse;
import org.sopt.makers.core.pagination.PageQuery;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.soptmap.MapTag;
import org.sopt.makers.domain.crew.soptmap.SoptMapSortType;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapCommandFacade;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2/map")
@RequiredArgsConstructor
public class SoptMapController implements SoptMapApi {

  private final SoptMapService soptMapService;
  private final SoptMapCommandFacade commands;

  @Override
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<BaseResponse<CreateSoptMapResponse>> create(
      @Valid @RequestBody SoptMapBodyRequest request, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        CREATE_SOPT_MAP, CreateSoptMapResponse.from(commands.create(request.toValues(), userId)));
  }

  @Override
  @PutMapping("/{soptMapId}")
  public ResponseEntity<BaseResponse<CreateSoptMapResponse>> update(
      @PathVariable Long soptMapId,
      @Valid @RequestBody SoptMapBodyRequest request,
      @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        UPDATE_SOPT_MAP,
        CreateSoptMapResponse.updated(commands.update(soptMapId, request.toValues(), userId)));
  }

  @Override
  @DeleteMapping("/{soptMapId}")
  public ResponseEntity<BaseResponse<Void>> delete(
      @PathVariable Long soptMapId, @CurrentUserId Long userId) {
    soptMapService.delete(soptMapId, userId);
    return ResponseFactory.typedSuccess(DELETE_SOPT_MAP);
  }

  @Override
  @GetMapping("/search/subway")
  public ResponseEntity<BaseResponse<SubwayStationResponse.ListResponse>> searchSubwayStations(
      @RequestParam(required = false) String keyword) {
    return ResponseFactory.typedSuccess(
        SEARCH_SUBWAY_STATION,
        new SubwayStationResponse.ListResponse(
            soptMapService.searchStations(keyword).stream()
                .map(SubwayStationResponse::from)
                .toList()));
  }

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<SoptMapPageResponse>> getSoptMaps(
      @Valid @ModelAttribute GetSoptMapsRequest request, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_SOPT_MAPS,
        SoptMapPageResponse.from(
            soptMapService.search(
                userId,
                request.categories(),
                request.sortTypeOrDefault(),
                request.stationKeyword(),
                new PageQuery(request.pageOrDefault(), request.takeOrDefault()))));
  }

  @Override
  @GetMapping("/{soptMapId}")
  public ResponseEntity<BaseResponse<SoptMapDetailResponse>> getSoptMap(
      @PathVariable Long soptMapId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_SOPT_MAP, SoptMapDetailResponse.from(soptMapService.getDetail(soptMapId, userId)));
  }

  @Override
  @PutMapping("/toggle/recommend/{soptMapId}")
  public ResponseEntity<BaseResponse<ToggleSoptMapRecommendResponse>> toggleRecommend(
      @PathVariable Long soptMapId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        TOGGLE_SOPT_MAP_RECOMMEND,
        ToggleSoptMapRecommendResponse.from(soptMapService.toggleRecommend(soptMapId, userId)));
  }

  @Override
  @GetMapping("/event/{soptMapId}")
  public ResponseEntity<BaseResponse<SoptMapEventResponse>> checkEvent(
      @PathVariable Long soptMapId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        CHECK_SOPT_MAP_EVENT,
        new SoptMapEventResponse(soptMapService.checkEventWinning(soptMapId, userId)));
  }

  @Override
  @GetMapping("/gift/{soptMapId}")
  public ResponseEntity<BaseResponse<SoptMapGiftResponse>> getGift(
      @PathVariable Long soptMapId, @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_SOPT_MAP_GIFT, SoptMapGiftResponse.from(soptMapService.getGift(soptMapId, userId)));
  }

  @Override
  @GetMapping("/markers")
  public ResponseEntity<BaseResponse<SoptMapMarkersResponseDto>> markers(
      @RequestParam(required = false) List<MapTag> categories,
      @RequestParam(defaultValue = "LATEST") SoptMapSortType sortType,
      @RequestParam(required = false) String stationKeyword) {
    var rows = soptMapService.markers(categories, sortType, stationKeyword);
    var markers = new ArrayList<SoptMapMarkerDto>();
    for (int i = 0; i < rows.size(); i++) {
      var map = rows.get(i);
      var d = map.details();
      if (d.latitude() != null && d.longitude() != null)
        markers.add(
            new SoptMapMarkerDto(
                map.id(), map.placeName(), map.mapTags(), d.latitude(), d.longitude(), i));
    }
    return ResponseFactory.typedSuccess(GET_SOPT_MAPS, SoptMapMarkersResponseDto.of(markers));
  }
}
