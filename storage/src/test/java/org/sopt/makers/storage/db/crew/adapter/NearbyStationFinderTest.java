package org.sopt.makers.storage.db.crew.adapter;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.storage.db.crew.entity.SubwayStationEntity;
import org.sopt.makers.storage.db.crew.repository.SubwayStationJpaRepository;

class NearbyStationFinderTest {

  private final SubwayStationJpaRepository repository = mock(SubwayStationJpaRepository.class);
  private final NearbyStationFinder finder = new NearbyStationFinder(repository);

  // 홍대입구역 부근 기준점
  private static final BigDecimal LAT = new BigDecimal("37.5571");
  private static final BigDecimal LNG = new BigDecimal("126.9245");

  private SubwayStationEntity station(long id, String lat, String lng) {
    SubwayStationEntity station = mock(SubwayStationEntity.class);
    given(station.getId()).willReturn(id);
    given(station.getLatitude()).willReturn(new BigDecimal(lat));
    given(station.getLongitude()).willReturn(new BigDecimal(lng));
    return station;
  }

  @Test
  @DisplayName("반경 1km 이내 역을 가까운 순으로 최대 2개 반환한다")
  void nearest() {
    var rows =
        List.of(
            station(1, "37.5630", "126.9245"), // 약 650m
            station(2, "37.5575", "126.9245"), // 약 45m
            station(3, "37.5600", "126.9245"), // 약 320m
            station(4, "37.5680", "126.9245") // 약 1.2km (반경 밖)
            );
    given(repository.findAllByLatitudeBetweenAndLongitudeBetween(any(), any(), any(), any()))
        .willReturn(rows);

    assertThat(finder.findNearbyStationIds(LAT, LNG)).containsExactly(2L, 3L);
  }

  @Test
  @DisplayName("반경 안에 역이 없으면 빈 목록을 반환한다")
  void none() {
    var rows = List.of(station(4, "37.5680", "126.9245"));
    given(repository.findAllByLatitudeBetweenAndLongitudeBetween(any(), any(), any(), any()))
        .willReturn(rows);

    assertThat(finder.findNearbyStationIds(LAT, LNG)).isEmpty();
  }

  @Test
  @DisplayName("좌표가 없으면 조회하지 않고 빈 목록을 반환한다")
  void noCoordinate() {
    assertThat(finder.findNearbyStationIds(null, LNG)).isEmpty();
    then(repository).shouldHaveNoInteractions();
  }

  @Test
  @DisplayName("거리 계산: 위도 0.01도 차이는 약 1.11km")
  void distance() {
    double d = NearbyStationFinder.distanceMeters(37.0, 127.0, 37.01, 127.0);
    assertThat(d).isCloseTo(1112, within(5.0));
  }
}
