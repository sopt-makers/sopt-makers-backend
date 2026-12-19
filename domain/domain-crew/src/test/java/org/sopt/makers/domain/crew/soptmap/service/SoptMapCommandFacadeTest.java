package org.sopt.makers.domain.crew.soptmap.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.crew.soptmap.*;
import org.sopt.makers.domain.crew.soptmap.exception.SoptMapException;
import org.sopt.makers.domain.crew.soptmap.port.*;

class SoptMapCommandFacadeTest {
  private final SoptMapService service = mock(SoptMapService.class);
  private final PlaceLocationPort locations = mock(PlaceLocationPort.class);
  private final NearbyStationPort stations = mock(NearbyStationPort.class);
  private final SoptMapCommandFacade facade =
      new SoptMapCommandFacade(service, locations, stations, mock(SoptMapRepositoryPort.class));

  private SoptMap.Values stay(Integer nights) {
    return new SoptMap.Values(
        "숙소",
        null,
        List.of(MapTag.ACCOMMODATION),
        null,
        null,
        new SoptMap.Details(
            "장점",
            "단점",
            5,
            10000L,
            nights,
            "https://example.org/place",
            "서울",
            null,
            null,
            null,
            null));
  }

  @Test
  void 숙박비와_박수를_함께_입력해야_한다() {
    assertThatThrownBy(() -> facade.create(stay(null), 1L)).isInstanceOf(SoptMapException.class);
    verifyNoInteractions(locations, service);
  }

  @Test
  void 좌표_서비스가_실패해도_주소를_저장한다() {
    when(locations.resolve("서울")).thenReturn(PlaceLocation.addressOnly("서울"));
    facade.create(stay(2), 1L);
    verify(service).create(new SoptMapService.CreateSoptMapCommand(stay(2), List.of()), 1L);
    verifyNoInteractions(stations);
  }
}
