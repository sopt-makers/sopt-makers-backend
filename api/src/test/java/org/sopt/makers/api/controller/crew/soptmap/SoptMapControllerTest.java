package org.sopt.makers.api.controller.crew.soptmap;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.controller.crew.CrewChannelMockMvc;
import org.sopt.makers.domain.crew.soptmap.*;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapCommandFacade;
import org.sopt.makers.domain.crew.soptmap.service.SoptMapService;
import org.springframework.test.web.servlet.MockMvc;

class SoptMapControllerTest {

  private static final Long USER_ID = 10L;

  private final SoptMapService soptMapService = mock(SoptMapService.class);
  private final MockMvc mockMvc =
      CrewChannelMockMvc.of(
          new SoptMapController(soptMapService, mock(SoptMapCommandFacade.class)), USER_ID);

  @Test
  void 추천_토글은_장소와_인증_사용자를_전달하고_결과를_응답한다() throws Exception {
    when(soptMapService.toggleRecommend(3L, USER_ID))
        .thenReturn(new SoptMapService.ToggleRecommendResult(3L, true));

    mockMvc
        .perform(put("/api/v2/map/toggle/recommend/3"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.soptMapId").value(3))
        .andExpect(jsonPath("$.data.toggleStatus").value(true));

    verify(soptMapService).toggleRecommend(3L, USER_ID);
  }

  @Test
  void 마커는_좌표가_없는_행도_목록_순번에_포함한다() throws Exception {
    var missing =
        new SoptMap.Details(null, null, null, null, null, null, "서울", null, null, null, null);
    var located =
        missing.located(new PlaceLocation("서울", new BigDecimal("37.5"), new BigDecimal("127.1")));
    when(soptMapService.markers(null, SoptMapSortType.LATEST, null))
        .thenReturn(List.of(place(1L, missing), place(2L, located)));
    mockMvc
        .perform(get("/api/v2/map/markers"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.markers.length()").value(1))
        .andExpect(jsonPath("$.data.markers[0].order").value(1))
        .andExpect(jsonPath("$.data.markers[0].id").value(2));
  }

  private SoptMap place(Long id, SoptMap.Details details) {
    return new SoptMap(
        id, List.of(), "서울", "소개", List.of(MapTag.CAFE), null, null, details, USER_ID, null, null);
  }
}
