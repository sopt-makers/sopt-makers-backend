package org.sopt.makers.api.controller.admin.officialnotice;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.common.exception.GlobalExceptionHandler;
import org.sopt.makers.api.common.resolver.CurrentUserIdArgumentResolver;
import org.sopt.makers.api.common.security.authentication.CustomAuthentication;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeImageService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeAuthor;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeDetailView;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeListResult;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService.NoticeView;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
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
          .setCustomArgumentResolvers(
              new PageableHandlerMethodArgumentResolver(), new CurrentUserIdArgumentResolver())
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

  @BeforeEach
  void signInAsAdmin() {
    SecurityContextHolder.getContext().setAuthentication(new CustomAuthentication("21", ""));
  }

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("예약 작성은 201과 공지 ID를 돌려준다")
  void createsReservedNotice() throws Exception {
    when(service.createNotice(any(), eq(21L))).thenReturn(7L);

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
  @DisplayName("수정은 요청한 관리자 id를 수정자로 넘긴다")
  void passesAdminIdOnUpdate() throws Exception {
    mvc.perform(
            put(BASE + "/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"title":"제목","content":"본문","linkType":"NONE","imageUrls":[]}
                    """))
        .andExpect(status().isOk());

    verify(service).updateNotice(eq(7L), any(), eq(21L));
  }

  @Test
  @DisplayName("대상 인원은 targetCount로 내려주고, 전체 발송은 null이다")
  void getsTargetCount() throws Exception {
    when(service.getTargetCount(AlarmTargetType.ACTIVE, AlarmTargetPart.SERVER)).thenReturn(24);
    // Mockito는 Integer 반환에 0을 돌려주므로 null을 명시한다
    when(service.getTargetCount(AlarmTargetType.ALL, null)).thenReturn(null);

    mvc.perform(get(BASE + "/target-count").param("targetType", "ACTIVE").param("part", "SERVER"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("공지 발송 대상 인원 조회 성공"))
        .andExpect(jsonPath("$.data.targetCount").value(24));
    mvc.perform(get(BASE + "/target-count").param("targetType", "ALL"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.targetCount").value(nullValue()));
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
            TIME,
            null,
            null);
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
    when(service.getNotice(7L))
        .thenReturn(
            new NoticeDetailView(
                new NoticeView(
                    notice,
                    alarm,
                    AlarmStatus.SCHEDULED,
                    null,
                    false,
                    NoticeReminderSummary.NONE,
                    null),
                new NoticeAuthor(21L, "메이커스"),
                null));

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
        .andExpect(jsonPath("$.data.intendedAt").value("2030-01-01T11:00:00"))
        .andExpect(jsonPath("$.data.targetCount").value(nullValue()))
        .andExpect(jsonPath("$.data.editedAfterSend").value(false))
        .andExpect(jsonPath("$.data.readCount").value(nullValue()))
        .andExpect(jsonPath("$.data.reminderCount").value(0))
        .andExpect(jsonPath("$.data.lastRemindedAt").value(nullValue()))
        .andExpect(jsonPath("$.data.createdBy.id").value(21))
        .andExpect(jsonPath("$.data.createdBy.name").value("메이커스"))
        .andExpect(jsonPath("$.data.updatedBy").value(nullValue()));

    when(service.getNotice(8L))
        .thenReturn(
            new NoticeDetailView(
                new NoticeView(
                    notice,
                    alarm,
                    AlarmStatus.COMPLETED,
                    null,
                    false,
                    NoticeReminderSummary.NONE,
                    5L),
                null,
                null));
    mvc.perform(get(BASE + "/8"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.readCount").value(5));

    when(service.getNotices(null, null, 0, 20))
        .thenReturn(
            new NoticeListResult(
                List.of(
                    new NoticeView(
                        notice,
                        alarm,
                        AlarmStatus.COMPLETED,
                        3,
                        true,
                        new NoticeReminderSummary(2, TIME.plusHours(3)),
                        2L)),
                1));
    mvc.perform(get(BASE))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.notices[0].content").value("본문"))
        .andExpect(jsonPath("$.data.notices[0].targetCount").value(3))
        .andExpect(jsonPath("$.data.notices[0].editedAfterSend").value(true))
        .andExpect(jsonPath("$.data.notices[0].readCount").value(2))
        .andExpect(jsonPath("$.data.notices[0].reminderCount").value(2))
        .andExpect(jsonPath("$.data.notices[0].lastRemindedAt").value("2030-01-01T13:00:00"));
  }

  @Test
  @DisplayName("리마인드는 201과 레거시 성공 문구를 돌려주고 data는 없다")
  void sendsReminder() throws Exception {
    mvc.perform(post(BASE + "/7/reminders"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.message").value("공지 리마인드 발송 성공"))
        .andExpect(jsonPath("$.data").doesNotExist());
    verify(service).sendReminder(7L);

    doThrow(new OfficialNoticeException(OfficialNoticeFailure.NOTICE_NOT_SENT))
        .when(service)
        .sendReminder(8L);
    mvc.perform(post(BASE + "/8/reminders"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("발송되지 않은 공지는 리마인드할 수 없습니다."));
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
