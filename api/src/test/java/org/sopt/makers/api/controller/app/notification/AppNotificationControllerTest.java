package org.sopt.makers.api.controller.app.notification;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NEWS;
import static org.sopt.makers.domain.app.notification.NotificationCategory.NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;
import static org.sopt.makers.domain.app.notification.exception.NotificationFailure.BULK_READ_NOT_ALLOWED_CATEGORY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.controller.app.AppChannelMockMvc;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.sopt.makers.domain.app.notification.NotificationType;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.service.AppNotificationService;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

class AppNotificationControllerTest {

  private static final Long USER_ID = 1L;
  private static final String READ_RESPONSE =
      """
      {"success": true, "message": "알림 읽음 처리에 성공했습니다.", "data": null}
      """;

  private final AppNotificationService appNotificationService = mock(AppNotificationService.class);
  private final MockMvc mockMvc =
      AppChannelMockMvc.of(new AppNotificationController(appNotificationService), USER_ID);

  @Test
  void 목록_항목에_noticeId를_내려준다() throws Exception {
    when(appNotificationService.getNotifications(USER_ID, null, 0, 10))
        .thenReturn(
            List.of(
                notification("n-official", OFFICIAL_NOTICE, 4242L),
                notification("n-news", NEWS, null)));

    mockMvc
        .perform(get("/api/v2/notification/all"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "success": true,
                      "message": "알림 목록 조회에 성공했습니다.",
                      "data": [
                        {
                          "notificationId": "n-official",
                          "userId": 1,
                          "title": "제목",
                          "content": "내용",
                          "category": "OFFICIAL_NOTICE",
                          "isRead": false,
                          "createdAt": "2026-12-23T14:00:00",
                          "noticeId": 4242
                        },
                        {
                          "notificationId": "n-news",
                          "userId": 1,
                          "title": "제목",
                          "content": "내용",
                          "category": "NEWS",
                          "isRead": false,
                          "createdAt": "2026-12-23T14:00:00",
                          "noticeId": null
                        }
                      ]
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void 목록을_공식_공지_카테고리로_걸러_조회한다() throws Exception {
    mockMvc
        .perform(get("/api/v2/notification/all").param("category", "OFFICIAL_NOTICE"))
        .andExpect(status().isOk());
    verify(appNotificationService).getNotifications(USER_ID, OFFICIAL_NOTICE, 0, 10);
  }

  @Test
  void 상세에_공식_공지의_noticeId를_내려준다() throws Exception {
    when(appNotificationService.getNotification(USER_ID, "n-official"))
        .thenReturn(
            new Notification(
                1L,
                USER_ID,
                "n-official",
                "제목",
                "내용",
                NotificationType.SEND,
                OFFICIAL_NOTICE,
                "home/notification",
                "https://sopt.org",
                4242L,
                true,
                LocalDateTime.of(2026, 12, 23, 14, 0),
                LocalDateTime.of(2026, 12, 23, 15, 30)));

    mockMvc
        .perform(get("/api/v2/notification/detail/n-official"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "success": true,
                      "message": "알림 상세 조회에 성공했습니다.",
                      "data": {
                        "notificationId": "n-official",
                        "userId": 1,
                        "title": "제목",
                        "content": "내용",
                        "deepLink": "home/notification",
                        "webLink": "https://sopt.org",
                        "createdAt": "2026-12-23T14:00:00",
                        "updatedAt": "2026-12-23T15:30:00",
                        "noticeId": 4242
                      }
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void 상세에서_일반_알림의_noticeId는_null이다() throws Exception {
    when(appNotificationService.getNotification(USER_ID, "n-news"))
        .thenReturn(notification("n-news", NEWS, null));

    mockMvc
        .perform(get("/api/v2/notification/detail/n-news"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.noticeId").value(nullValue()));
  }

  @Test
  void read_경로로_단건_읽음_처리() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read/abc-1"))
        .andExpect(status().isOk())
        .andExpect(content().json(READ_RESPONSE, JsonCompareMode.STRICT));
    verify(appNotificationService).markAsRead(USER_ID, "abc-1");
  }

  @Test
  void 단건_읽음_처리는_category를_보지_않는다() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read/abc-1").param("category", "ABC"))
        .andExpect(status().isOk());
    verify(appNotificationService).markAsRead(USER_ID, "abc-1");
  }

  @Test
  void read_경로로_전체_읽음_처리() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read"))
        .andExpect(status().isOk())
        .andExpect(content().json(READ_RESPONSE, JsonCompareMode.STRICT));
    verify(appNotificationService).markAllAsRead(USER_ID, null);
  }

  @Test
  void 전체_읽음_처리에_category를_반복해서_보낼_수_있다() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", "NOTICE", "NEWS"))
        .andExpect(status().isOk());
    verify(appNotificationService).markAllAsRead(USER_ID, List.of(NOTICE, NEWS));
  }

  @Test
  void 전체_읽음_처리에_category를_쉼표로_이어_보낼_수_있다() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", "NOTICE,NEWS"))
        .andExpect(status().isOk());
    verify(appNotificationService).markAllAsRead(USER_ID, List.of(NOTICE, NEWS));
  }

  @Test
  void 전체_읽음_처리에_빈_category를_보내면_생략과_같다() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", ""))
        .andExpect(status().isOk());
    verify(appNotificationService).markAllAsRead(USER_ID, List.of());
  }

  @Test
  void 전체_읽음_처리에_빈_category가_섞여도_받는다() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", "NEWS", ""))
        .andExpect(status().isOk());
    verify(appNotificationService).markAllAsRead(USER_ID, Arrays.asList(NEWS, null));
  }

  @Test
  void 전체_읽음_처리에_공식_공지가_있으면_400() throws Exception {
    doThrow(new NotificationException(BULK_READ_NOT_ALLOWED_CATEGORY))
        .when(appNotificationService)
        .markAllAsRead(USER_ID, List.of(NOTICE, OFFICIAL_NOTICE));

    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", "NOTICE,OFFICIAL_NOTICE"))
        .andExpect(status().isBadRequest())
        .andExpect(
            content()
                .json(
                    """
                    {"success": false, "message": "일괄 읽음 처리할 수 없는 알림 카테고리입니다.", "data": null}
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void 전체_읽음_처리에_없는_category를_보내면_400() throws Exception {
    mockMvc
        .perform(patch("/api/v2/notification/read").param("category", "ABC"))
        .andExpect(status().isBadRequest());
    verify(appNotificationService, never()).markAllAsRead(anyLong(), any());
  }

  @Test
  void read_없는_경로는_받지_않는다() throws Exception {
    mockMvc.perform(patch("/api/v2/notification/abc-2")).andExpect(status().isNotFound());
    mockMvc.perform(patch("/api/v2/notification")).andExpect(status().isNotFound());
    verify(appNotificationService, never()).markAsRead(anyLong(), any());
    verify(appNotificationService, never()).markAllAsRead(anyLong(), any());
  }

  private Notification notification(
      String notificationId, NotificationCategory category, Long noticeId) {
    return new Notification(
        1L,
        USER_ID,
        notificationId,
        "제목",
        "내용",
        NotificationType.SEND,
        category,
        null,
        null,
        noticeId,
        false,
        LocalDateTime.of(2026, 12, 23, 14, 0),
        LocalDateTime.of(2026, 12, 23, 14, 0));
  }
}
