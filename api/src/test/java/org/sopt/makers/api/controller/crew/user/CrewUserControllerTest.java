package org.sopt.makers.api.controller.crew.user;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.controller.crew.CrewChannelMockMvc;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.crew.meeting.MeetingUser;
import org.sopt.makers.domain.crew.meeting.service.CrewMeetingQueryService;
import org.sopt.makers.domain.user.Activity;
import org.springframework.test.web.servlet.MockMvc;

class CrewUserControllerTest {
  private final CrewMeetingQueryService queries = mock(CrewMeetingQueryService.class);
  private final MockMvc mvc = CrewChannelMockMvc.of(new CrewUserController(queries), 10L);

  @Test
  void 프로필은_활동기수를_중복없이_내림차순으로_반환한다() throws Exception {
    var old = Activity.of(36, null, Part.SERVER, true);
    var recent = Activity.of(38, null, Part.SERVER, true);
    when(queries.profile(10L))
        .thenReturn(new MeetingUser(10L, "이름", null, List.of(old, recent, old)));
    mvc.perform(get("/user/v2/profile/me"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(10))
        .andExpect(jsonPath("$.data.orgId").value(10))
        .andExpect(jsonPath("$.data.hasActivities").value(true))
        .andExpect(jsonPath("$.data.generations.length()").value(2))
        .andExpect(jsonPath("$.data.generations[0]").value(38))
        .andExpect(jsonPath("$.data.generations[1]").value(36));
  }

  @Test
  void 신청내역이_없으면_빈_배열과_0을_반환한다() throws Exception {
    mvc.perform(get("/user/v2/apply"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.apply").isEmpty())
        .andExpect(jsonPath("$.data.count").value(0));
    verify(queries).applied(10L);
  }
}
