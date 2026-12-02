package org.sopt.makers.api.controller.admin.officialnotice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.common.exception.GlobalExceptionHandler;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeImageService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeView;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** 레거시 operation 공지 API와 같은 응답 형식인지 확인한다. */
class AdminOfficialNoticeControllerTest {

  private static final String BASE = "/api/v1/notices";
  private static final LocalDateTime TIME = LocalDateTime.of(2030, 1, 1, 10, 0);

  private final OfficialNoticeService service = mock(OfficialNoticeService.class);
  private final OfficialNoticeImageService imageService = mock(OfficialNoticeImageService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new AdminOfficialNoticeController(service, imageService))
          .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

  @Test
  @DisplayName("예약 작성은 201과 공지 ID를 돌려준다")
  void createsReservedNotice() throws Exception {
    when(service.createNotice(any())).thenReturn(7L);

    mvc.perform(
            post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"sendType":"RESERVED","title":"제목","content":"본문","targetType":"CSV",
                     "targetList":["1"],"linkType":"NONE","imageUrls":[],
                     "postDate":"2030-01-01","postTime":"12:00"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("공지 예약 발송 성공"))
        .andExpect(jsonPath("$.data.id").value(7));
  }

  @Test
  @DisplayName("필수 값이 없으면 서비스를 부르지 않고 400을 돌려준다")
  void rejectsMissingFields() throws Exception {
    mvc.perform(
            post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"sendType\":\"INSTANT\",\"title\":\"\"}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  @DisplayName("상세는 enum을 이름으로, 이미지는 1부터 순서를 붙여 내려준다")
  void getsNoticeDetail() throws Exception {
    OfficialNotice notice =
        new OfficialNotice(
            7L,
            "제목",
            "본문",
            AlarmLinkType.WEB,
            "https://sopt.org",
            List.of("a.png", "b.png"),
            null,
            TIME,
            TIME);
    Alarm alarm =
        new Alarm(
            20L,
            AlarmStatus.SCHEDULED,
            AlarmType.RESERVED,
            AlarmTarget.all(37),
            AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE),
            TIME.plusHours(1),
            null,
            TIME,
            7L);
    when(service.getNotice(7L)).thenReturn(new NoticeView(notice, alarm, AlarmStatus.SCHEDULED));

    mvc.perform(get(BASE + "/7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(7))
        .andExpect(jsonPath("$.data.link").value("https://sopt.org"))
        .andExpect(jsonPath("$.data.linkType").value("WEB"))
        .andExpect(jsonPath("$.data.status").value("SCHEDULED"))
        .andExpect(jsonPath("$.data.sendType").value("RESERVED"))
        .andExpect(jsonPath("$.data.targetType").value("ALL"))
        .andExpect(jsonPath("$.data.targetGeneration").value(37))
        .andExpect(jsonPath("$.data.images[1].url").value("b.png"))
        .andExpect(jsonPath("$.data.images[1].displayOrder").value(2))
        .andExpect(jsonPath("$.data.intendedAt").value("2030-01-01T11:00:00"));
  }

  @Test
  @DisplayName("업무 오류는 레거시와 같은 문구로 돌려준다")
  void returnsFailureMessage() throws Exception {
    when(service.getNotice(1L))
        .thenThrow(new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));

    mvc.perform(get(BASE + "/1"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.message").value("공지가 존재하지 않습니다."));
  }
}
