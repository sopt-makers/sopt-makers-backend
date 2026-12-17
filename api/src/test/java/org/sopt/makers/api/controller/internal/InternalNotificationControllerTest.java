package org.sopt.makers.api.controller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.sopt.makers.api.controller.app.AppChannelMockMvc;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.RegisterNotificationCommand;
import org.sopt.makers.domain.app.notification.service.AppNotificationService;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class InternalNotificationControllerTest {

  private final AppNotificationService appNotificationService = mock(AppNotificationService.class);
  private final MockMvc mockMvc =
      AppChannelMockMvc.ofAnonymous(new InternalNotificationController(appNotificationService));

  @Test
  void 공식_공지_카테고리와_noticeId를_받는다() throws Exception {
    RegisterNotificationCommand command =
        register(
            """
            {
              "id": "alarm-1",
              "type": "SEND",
              "userIds": ["1", "7"],
              "title": "제목",
              "category": "OFFICIAL_NOTICE",
              "noticeId": 4242
            }
            """);

    assertThat(command.category()).isEqualTo(NotificationCategory.OFFICIAL_NOTICE);
    assertThat(command.noticeId()).isEqualTo(4242L);
    assertThat(command.userIds()).containsExactly(1L, 7L);
  }

  @Test
  void noticeId_필드가_없으면_null로_받는다() throws Exception {
    RegisterNotificationCommand command =
        register(
            """
            {"id": "alarm-1", "type": "SEND_ALL", "title": "제목", "category": "NEWS"}
            """);

    assertThat(command.noticeId()).isNull();
  }

  @Test
  void noticeId가_null이어도_받는다() throws Exception {
    RegisterNotificationCommand command =
        register(
            """
            {"id": "alarm-1", "type": "SEND_ALL", "title": "제목", "category": "NEWS", "noticeId": null}
            """);

    assertThat(command.noticeId()).isNull();
  }

  @Test
  void 소문자_카테고리는_받지_않는다() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/internal/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"id": "alarm-1", "type": "SEND_ALL", "title": "제목", "category": "official_notice"}
                    """))
        .andExpect(status().isBadRequest());
    verify(appNotificationService, never()).register(any());
  }

  private RegisterNotificationCommand register(String body) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/internal/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isOk());
    ArgumentCaptor<RegisterNotificationCommand> captor =
        ArgumentCaptor.forClass(RegisterNotificationCommand.class);
    verify(appNotificationService).register(captor.capture());
    return captor.getValue();
  }
}
