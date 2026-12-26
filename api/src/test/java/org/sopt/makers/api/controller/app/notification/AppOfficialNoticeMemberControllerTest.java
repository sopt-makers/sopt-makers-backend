package org.sopt.makers.api.controller.app.notification;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.sopt.makers.domain.app.notification.exception.NotificationFailure.NOT_FOUND_NOTIFICATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sopt.makers.api.controller.app.AppChannelMockMvc;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Member;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Members;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

class AppOfficialNoticeMemberControllerTest {

  private static final Long USER_ID = 1L;

  private final OfficialNoticeMemberService officialNoticeMemberService =
      mock(OfficialNoticeMemberService.class);
  private final MockMvc mockMvc =
      AppChannelMockMvc.of(
          new AppOfficialNoticeMemberController(officialNoticeMemberService), USER_ID);

  @Test
  void 읽은_멤버와_안_읽은_멤버를_인원수와_함께_내려준다() throws Exception {
    when(officialNoticeMemberService.getMembers(USER_ID, 4242L))
        .thenReturn(
            new Members(
                List.of(
                    new Member(1L, "김솝트", "https://img/1.png", "서버"),
                    new Member(7L, "가나다", null, "기획")),
                List.of(new Member(9L, null, null, null))));

    mockMvc
        .perform(get("/api/v2/official-notices/4242/members"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "success": true,
                      "message": "공식 공지 확인 멤버 조회에 성공했습니다.",
                      "data": {
                        "readCount": 2,
                        "unreadCount": 1,
                        "readMembers": [
                          {"userId": 1, "name": "김솝트", "profileImage": "https://img/1.png", "part": "서버"},
                          {"userId": 7, "name": "가나다", "profileImage": null, "part": "기획"}
                        ],
                        "unreadMembers": [
                          {"userId": 9, "name": null, "profileImage": null, "part": null}
                        ]
                      }
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void 알림_기록이_없는_공지를_조회하면_404() throws Exception {
    when(officialNoticeMemberService.getMembers(USER_ID, 4242L))
        .thenThrow(new NotificationException(NOT_FOUND_NOTIFICATION));

    mockMvc
        .perform(get("/api/v2/official-notices/4242/members"))
        .andExpect(status().isNotFound())
        .andExpect(
            content()
                .json(
                    """
                    {"success": false, "message": "존재하지 않는 알림입니다.", "data": null}
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void noticeId가_숫자가_아니면_400() throws Exception {
    mockMvc.perform(get("/api/v2/official-notices/abc/members")).andExpect(status().isBadRequest());
  }

  @ParameterizedTest
  @ValueSource(longs = {0L, 4L})
  void 확인_인원수만_내려준다(long readCount) throws Exception {
    when(officialNoticeMemberService.getReadCount(4242L)).thenReturn(readCount);

    mockMvc
        .perform(get("/api/v2/official-notices/4242/read-count"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "success": true,
                      "message": "공식 공지 확인 인원수 조회에 성공했습니다.",
                      "data": {"readCount": %d}
                    }
                    """
                        .formatted(readCount),
                    JsonCompareMode.STRICT));
  }

  @Test
  void 확인_인원수_조회의_noticeId가_숫자가_아니면_400() throws Exception {
    mockMvc
        .perform(get("/api/v2/official-notices/abc/read-count"))
        .andExpect(status().isBadRequest());
  }
}
