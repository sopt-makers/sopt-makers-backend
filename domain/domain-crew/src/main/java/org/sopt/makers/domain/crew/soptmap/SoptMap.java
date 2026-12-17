package org.sopt.makers.domain.crew.soptmap;

import static org.sopt.makers.domain.crew.soptmap.exception.SoptMapFailure.FORBIDDEN_SOPT_MAP;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.sopt.makers.domain.crew.soptmap.exception.SoptMapException;

public record SoptMap(
    Long id,
    List<Long> nearbyStationIds,
    String placeName,
    String description,
    List<MapTag> mapTags,
    String naverLink,
    String kakaoLink,
    Details details,
    Long creatorId,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {

  public SoptMap {
    nearbyStationIds = nearbyStationIds == null ? List.of() : List.copyOf(nearbyStationIds);
    mapTags = mapTags == null ? List.of() : List.copyOf(mapTags);
  }

  public static SoptMap create(Long creatorId, Values values, List<Long> stationIds) {
    return new SoptMap(
        null,
        stationIds,
        values.placeName(),
        values.description(),
        values.mapTags(),
        values.naverLink(),
        values.kakaoLink(),
        values.details(),
        creatorId,
        null,
        null);
  }

  public SoptMap update(Values values, List<Long> stationIds) {
    return new SoptMap(
        id,
        stationIds,
        values.placeName(),
        values.description(),
        values.mapTags(),
        values.naverLink(),
        values.kakaoLink(),
        values.details(),
        creatorId,
        createdAt,
        updatedAt);
  }

  public void validateCreator(Long userId) {
    if (!Objects.equals(creatorId, userId)) {
      throw new SoptMapException(FORBIDDEN_SOPT_MAP);
    }
  }

  public record Values(
      String placeName,
      String description,
      List<MapTag> mapTags,
      String naverLink,
      String kakaoLink,
      Details details) {}

  public record Details(
      String goodPoint,
      String badPoint,
      Integer capacity,
      Long totalPrice,
      Integer nights,
      String reservationLink,
      String roadAddress,
      String detailAddress,
      String kakaoPlaceName,
      BigDecimal latitude,
      BigDecimal longitude) {
    public Details located(PlaceLocation location) {
      return new Details(
          goodPoint,
          badPoint,
          capacity,
          totalPrice,
          nights,
          reservationLink,
          location.roadAddress(),
          detailAddress,
          kakaoPlaceName,
          location.latitude(),
          location.longitude());
    }
  }
}
