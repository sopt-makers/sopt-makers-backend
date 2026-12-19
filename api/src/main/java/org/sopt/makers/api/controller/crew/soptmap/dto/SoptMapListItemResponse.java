package org.sopt.makers.api.controller.crew.soptmap.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import org.sopt.makers.domain.crew.soptmap.MapTag;
import org.sopt.makers.domain.crew.soptmap.SoptMap;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapService;

public record SoptMapListItemResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String placeName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String description,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<MapTag> mapTags,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> subwayStationNames,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long recommendCount,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Boolean isRecommended,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String kakaoLink,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String naverLink,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String creatorName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Boolean isCreator,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String goodPoint,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String badPoint,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) Integer capacity,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) Long totalPrice,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) Integer nights,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String reservationLink,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String roadAddress,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String detailAddress,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) String kakaoPlaceName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) BigDecimal latitude,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) BigDecimal longitude) {

  public static SoptMapListItemResponse from(SoptMapService.SoptMapView view) {
    SoptMap map = view.soptMap();
    return new SoptMapListItemResponse(
        map.id(),
        map.placeName(),
        map.description(),
        map.mapTags(),
        view.stationNames(),
        view.recommendCount(),
        view.isRecommended(),
        map.kakaoLink(),
        map.naverLink(),
        view.creatorName(),
        view.isCreator(),
        map.details().goodPoint(),
        map.details().badPoint(),
        map.details().capacity(),
        map.details().totalPrice(),
        map.details().nights(),
        map.details().reservationLink(),
        map.details().roadAddress(),
        map.details().detailAddress(),
        map.details().kakaoPlaceName(),
        map.details().latitude(),
        map.details().longitude());
  }
}
