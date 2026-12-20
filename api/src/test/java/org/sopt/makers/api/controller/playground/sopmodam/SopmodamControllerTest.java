package org.sopt.makers.api.controller.playground.sopmodam;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamAnswerList;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SopmodamControllerTest {

  private static final Long ROUND_ID = 1L;

  private final SopmodamService sopmodamService = mock(SopmodamService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new SopmodamController(sopmodamService)).build();

  @Test
  @DisplayName("답변 공개 마감이 지나 공개 답변 목록이 없으면 204 이고 본문이 없다")
  void answersAfterRevealEndAreNoContent() throws Exception {
    when(sopmodamService.getAnswers(ROUND_ID)).thenReturn(Optional.empty());

    mvc.perform(get("/api/v1/sopmodam/rounds/{roundId}/answers", ROUND_ID))
        .andExpect(status().isNoContent())
        .andExpect(content().string(""));
  }

  @Test
  @DisplayName("공개 답변 목록이 있으면 200 으로 감싸서 내려준다")
  void answersBeforeRevealEndAreOk() throws Exception {
    SopmodamQuestion question = new SopmodamQuestion(10L, ROUND_ID, "선정된 질문", true, 3);
    when(sopmodamService.getAnswers(ROUND_ID))
        .thenReturn(
            Optional.of(new SopmodamAnswerList(ROUND_ID, "SOPT 첫 협업", question, List.of())));

    mvc.perform(get("/api/v1/sopmodam/rounds/{roundId}/answers", ROUND_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.roundId").value(ROUND_ID));
  }
}
