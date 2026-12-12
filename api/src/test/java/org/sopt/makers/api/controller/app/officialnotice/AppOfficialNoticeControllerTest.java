package org.sopt.makers.api.controller.app.officialnotice;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.controller.app.AppChannelMockMvc;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.service.AppOfficialNoticeService;
import org.springframework.test.web.servlet.MockMvc;

/** 앱팀에 공유한 공지 상세 계약(레거시와 같은 형식)을 확인한다. */
class AppOfficialNoticeControllerTest {

  private static final LocalDateTime TIME = LocalDateTime.of(2030, 1, 1, 10, 0);

  private final AppOfficialNoticeService service = mock(AppOfficialNoticeService.class);
  private final MockMvc mvc = AppChannelMockMvc.of(new AppOfficialNoticeController(service), 10L);

  @Test
  @DisplayName("받은 공지의 본문과 이미지를 순서대로 내려준다")
  void getsNotice() throws Exception {
    when(service.getReceivedNotice(10L, 7L))
        .thenReturn(
            new OfficialNotice(
                7L,
                "제목",
                "본문",
                AlarmLinkType.NONE,
                null,
                List.of("a.png", "b.png"),
                null,
                TIME,
                TIME.plusHours(1),
                null,
                null));

    mvc.perform(get("/api/v1/app/notices/7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.id").value(7))
        .andExpect(jsonPath("$.data.title").value("제목"))
        .andExpect(jsonPath("$.data.content").value("본문"))
        .andExpect(jsonPath("$.data.linkType").value("NONE"))
        .andExpect(jsonPath("$.data.link").value(nullValue()))
        .andExpect(jsonPath("$.data.images.length()").value(2))
        .andExpect(jsonPath("$.data.images[0].url").value("a.png"))
        .andExpect(jsonPath("$.data.images[0].displayOrder").value(1))
        .andExpect(jsonPath("$.data.images[1].url").value("b.png"))
        .andExpect(jsonPath("$.data.images[1].displayOrder").value(2))
        .andExpect(jsonPath("$.data.createdAt").value("2030-01-01T10:00:00"))
        .andExpect(jsonPath("$.data.updatedAt").value("2030-01-01T11:00:00"));
  }

  @Test
  @DisplayName("볼 수 없는 공지는 404다")
  void hidesNotice() throws Exception {
    when(service.getReceivedNotice(10L, 7L))
        .thenThrow(new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));

    mvc.perform(get("/api/v1/app/notices/7"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false));
  }
}
