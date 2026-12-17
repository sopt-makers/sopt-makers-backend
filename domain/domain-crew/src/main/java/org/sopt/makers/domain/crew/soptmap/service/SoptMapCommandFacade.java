package org.sopt.makers.domain.crew.soptmap.service;

import java.net.URI;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.crew.soptmap.*;
import org.sopt.makers.domain.crew.soptmap.exception.*;
import org.sopt.makers.domain.crew.soptmap.port.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SoptMapCommandFacade {
  private final SoptMapService service;
  private final PlaceLocationPort locations;
  private final NearbyStationPort stations;
  private final SoptMapRepositoryPort repository;

  public SoptMapService.CreatedSoptMap create(SoptMap.Values values, Long userId) {
    validate(values);
    var loc = locations.resolve(values.details().roadAddress());
    return service.create(
        new SoptMapService.CreateSoptMapCommand(located(values, loc), nearby(loc)), userId);
  }

  public Long update(Long id, SoptMap.Values values, Long userId) {
    validate(values);
    var previous = service.forUpdate(id, userId);
    var d = previous.details();
    if (values.details().roadAddress().equals(d.roadAddress())
        && d.latitude() != null
        && d.longitude() != null) {
      var loc = new PlaceLocation(d.roadAddress(), d.latitude(), d.longitude());
      return service.update(
          id,
          new SoptMapService.UpdateSoptMapCommand(
              located(values, loc), previous.nearbyStationIds()),
          userId);
    }
    var loc = locations.resolve(values.details().roadAddress());
    return service.update(
        id, new SoptMapService.UpdateSoptMapCommand(located(values, loc), nearby(loc)), userId);
  }

  private List<Long> nearby(PlaceLocation loc) {
    return loc.hasCoordinate()
        ? stations.findNearbyStationIds(loc.latitude(), loc.longitude())
        : List.of();
  }

  private SoptMap.Values located(SoptMap.Values v, PlaceLocation loc) {
    return new SoptMap.Values(
        v.placeName(),
        v.description(),
        v.mapTags(),
        v.naverLink(),
        v.kakaoLink(),
        v.details().located(loc));
  }

  private void validate(SoptMap.Values v) {
    var d = v.details();
    if (v.mapTags().size() != 1
        || (v.mapTags().contains(MapTag.ACCOMMODATION)
            ? blank(d.goodPoint())
                || blank(d.badPoint())
                || !validLink(d.reservationLink())
                || (d.totalPrice() == null) != (d.nights() == null)
            : blank(v.description())))
      throw new SoptMapException(SoptMapFailure.INVALID_SOPT_MAP_VALUE);
  }

  private boolean blank(String value) {
    return value == null || value.isBlank();
  }

  private boolean validLink(String value) {
    if (blank(value)) return false;
    try {
      URI uri = URI.create(value.strip());
      return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
          && uri.getHost() != null
          && uri.getHost().contains(".")
          && uri.getUserInfo() == null;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  public record BackfillResult(
      int targets, int succeeded, List<Long> failedIds, Long nextCursor, boolean interrupted) {}

  public BackfillResult backfill(long afterId, int limit) {
    int size = Math.clamp(limit, 1, 200);
    var targets = repository.missingLocations(afterId, size);
    List<Long> failures = new ArrayList<>();
    long cursor = afterId;
    int success = 0;
    for (var target : targets) {
      if (Thread.currentThread().isInterrupted())
        return new BackfillResult(targets.size(), success, failures, cursor, true);
      cursor = target.id();
      String address = target.details().roadAddress();
      try {
        var loc = locations.resolve(address);
        if (loc.hasCoordinate() && repository.fillLocation(cursor, address, loc, nearby(loc))) {
          success++;
          continue;
        }
      } catch (RuntimeException ex) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("솝맵 좌표 보완 실패 id={}", cursor);
      }
      failures.add(cursor);
    }
    return new BackfillResult(
        targets.size(), success, failures, targets.size() == size ? cursor : null, false);
  }
}
