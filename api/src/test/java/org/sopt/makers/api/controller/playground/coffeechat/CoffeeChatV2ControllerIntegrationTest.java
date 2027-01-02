package org.sopt.makers.api.controller.playground.coffeechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.sopt.makers.api.common.security.authentication.CustomAuthentication;
import org.sopt.makers.clients.sms.exception.SmsException;
import org.sopt.makers.clients.sms.exception.SmsFailure;
import org.sopt.makers.domain.auth.port.OAuthAuthenticatorPort;
import org.sopt.makers.domain.auth.port.SmsSenderPort;
import org.sopt.makers.domain.auth.port.TokenIssuerPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatSmsPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(
    properties = "spring.datasource.url=jdbc:h2:mem:coffeechat;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class CoffeeChatV2ControllerIntegrationTest {

  private static final String BASE = "/api/v2/members/coffeechat";
  private static final List<String> TABLES =
      List.of(
          "coffee_chat_review",
          "coffee_chat_history",
          "coffee_chat",
          "anonymous_profile_image",
          "user_careers",
          "user_activity_histories",
          "users");

  @MockitoBean OAuthAuthenticatorPort oAuthAuthenticatorPort;
  @MockitoBean TokenIssuerPort tokenIssuerPort;
  @MockitoBean SmsSenderPort smsSenderPort;
  @MockitoBean OkHttpClient gabiaOkHttpClient;
  @MockitoBean CoffeeChatSmsPort coffeeChatSmsPort;

  @Autowired WebApplicationContext context;
  @Autowired JdbcTemplate jdbc;

  private final LocalDateTime now = LocalDateTime.now();
  private MockMvc mvc;
  private long me;
  private long worker;
  private long student;
  private long hidden;

  @BeforeEach
  void setUp() {
    cleanUp();
    mvc = MockMvcBuilders.webAppContextSetup(context).build();

    me = user("나회원", "솝트대학교");
    activity(me, 36, "SERVER", true);
    coffeeChat(1, me, false, "NONE", "BACKEND", "ETC", now.minusDays(40));

    worker = user("이직장", "한국대학교");
    activity(worker, 28, "WEB", true);
    activity(worker, 35, "DESIGN", true);
    activity(worker, 4, "DESIGN", false);
    career(worker, "토스", "인턴", false);
    career(worker, "구글", "Product Designer", true);
    coffeeChat(2, worker, true, "JUNIOR", "DESIGN", "PORTFOLIO,CAREER,ETC", now.minusDays(31));

    student = user("박학생", "서울대학교");
    activity(student, 36, "PLAN", true);
    coffeeChat(3, student, true, "NONE", "PLAN,ETC", "MEETING", now.minusDays(29));

    hidden = user("최숨김", "솝트대학교");
    coffeeChat(4, hidden, false, "INTERN", "DESIGN", "MEETING", now);

    SecurityContextHolder.getContext()
        .setAuthentication(new CustomAuthentication(String.valueOf(me), "", List.of()));
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
    cleanUp();
  }

  @Test
  @DisplayName("목록은 숨긴 내 커피챗을 맨 앞에, 나머지는 최신순으로 주고 다른 회원이 숨긴 커피챗은 뺀다")
  void listsVisibleCoffeeChats() throws Exception {
    mvc.perform(get(BASE))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.coffeeChatList[*].name", contains("나회원", "박학생", "이직장")))
        .andExpect(jsonPath("$.data.coffeeChatList[0].isMine").value(true))
        .andExpect(jsonPath("$.data.coffeeChatList[0].isBlind").value(true))
        .andExpect(jsonPath("$.data.coffeeChatList[0].career").value(nullValue()))
        .andExpect(jsonPath("$.data.coffeeChatList[0].organization").value("솝트대학교"))
        .andExpect(jsonPath("$.data.coffeeChatList[1].isNew").value(true))
        .andExpect(jsonPath("$.data.coffeeChatList[1].isBlind").value(false))
        .andExpect(jsonPath("$.data.coffeeChatList[2].isNew").value(false))
        .andExpect(jsonPath("$.data.coffeeChatList[2].career").value("직장 경험"))
        .andExpect(jsonPath("$.data.coffeeChatList[2].organization").value("구글"))
        .andExpect(jsonPath("$.data.coffeeChatList[2].companyJob").value("Product Designer"))
        .andExpect(
            jsonPath(
                "$.data.coffeeChatList[2].soptActivities", contains("35기 디자인", "4기 메이커스", "28기 웹")))
        .andExpect(
            jsonPath("$.data.coffeeChatList[2].topicTypeList", contains("포트폴리오", "커리어", "기타")));
  }

  @ParameterizedTest
  @CsvSource({
    "section, 디자인, 이직장",
    "topicType, 면접, 박학생",
    "career, 직장 경험, 이직장",
    "part, 디자인, 이직장",
    "search, 토스, 이직장",
    "search, 서울대, 박학생",
    "search, 이직, 이직장"
  })
  @DisplayName("조건에 맞는 커피챗만 준다")
  void filters(String name, String value, String expected) throws Exception {
    mvc.perform(get(BASE).param(name, value))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.coffeeChatList[*].name", contains(expected)));
  }

  @Test
  @DisplayName("빈 문자열 조건은 무시하고, 없는 파트나 해당자가 없는 경력은 빈 배열을 준다")
  void handlesBlankAndUnmatchedFilters() throws Exception {
    mvc.perform(get(BASE).param("section", "").param("career", "").param("search", ""))
        .andExpect(jsonPath("$.data.coffeeChatList.length()").value(3));
    mvc.perform(get(BASE).param("part", "없는파트"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.coffeeChatList", empty()));
    mvc.perform(get(BASE).param("career", "프리랜서"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.coffeeChatList", empty()));
  }

  @ParameterizedTest
  @CsvSource({"section, 없는분야", "topicType, 없는주제", "career, 주니어 (0-3년)"})
  @DisplayName("정해진 값이 아닌 필터는 400을 준다")
  void rejectsInvalidFilter(String name, String value) throws Exception {
    mvc.perform(get(BASE).param(name, value))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("유효하지 않은 커피챗 필터 값입니다."));
  }

  @Test
  @DisplayName("후기는 최신 6개를 주고, 파트는 작성자의 가장 최근 SOPT 활동 파트다")
  void listsRecentReviews() throws Exception {
    jdbc.update("INSERT INTO anonymous_profile_image (id, image_url) VALUES (1, 'image')");
    for (int i = 1; i <= 7; i++) {
      jdbc.update(
          "INSERT INTO coffee_chat_review"
              + " (id, reviewer_id, coffee_chat_id, anonymous_profile_image, nickname, content)"
              + " VALUES (?, ?, 3, 1, '플둥이', ?)",
          i,
          worker,
          "후기" + i);
    }

    mvc.perform(get(BASE + "/reviews"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.coffeeChatReviewList[*].reviewId", contains(7, 6, 5, 4, 3, 2)))
        .andExpect(jsonPath("$.data.coffeeChatReviewList[0].part").value("디자인"))
        .andExpect(jsonPath("$.data.coffeeChatReviewList[0].content").value("후기7"))
        .andExpect(jsonPath("$.data.coffeeChatReviewList[0].profileImage").value("image"))
        .andExpect(jsonPath("$.data.coffeeChatReviewList[0].topicTypeList", contains("면접")));
  }

  @Test
  @DisplayName("상세는 칩이 있는 주제만 내려주고, 비어 있는 자기소개와 유의사항은 null로 준다")
  void getsSummary() throws Exception {
    mvc.perform(get(BASE + "/" + worker))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.memberId").value(worker))
        .andExpect(jsonPath("$.data.career").value("직장 경험"))
        .andExpect(jsonPath("$.data.introduction").value(nullValue()))
        .andExpect(jsonPath("$.data.guideline").value(nullValue()))
        .andExpect(jsonPath("$.data.meetingType").value("온/오프라인"))
        .andExpect(jsonPath("$.data.phone").doesNotExist())
        .andExpect(jsonPath("$.data.topicChipList[*].topicType", contains("포트폴리오")))
        .andExpect(
            jsonPath(
                "$.data.topicChipList[0].chipList[*].code",
                contains(
                    "PORTFOLIO_PROJECT_SELECTION",
                    "PORTFOLIO_CONTRIBUTION",
                    "PORTFOLIO_FEEDBACK")));
  }

  @Test
  @DisplayName("숨긴 커피챗은 본인만 상세를 볼 수 있다")
  void hidesBlindSummaryFromOthers() throws Exception {
    mvc.perform(get(BASE + "/" + hidden)).andExpect(status().isNotFound());
    mvc.perform(get(BASE + "/" + me))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.isBlind").value(true))
        .andExpect(jsonPath("$.data.topicChipList", empty()));
  }

  @Test
  @DisplayName("칩만으로 제안하면 문자를 보내고 같은 본문을 이력에 남긴다")
  void sendsRequestWithChips() throws Exception {
    sendRequest(worker, "\"chipCodeList\":[\"PORTFOLIO_FEEDBACK\"]")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("커피챗 신청 성공"));

    String body = "[포트폴리오]\n포트폴리오 피드백을 받고 싶어요";
    verify(coffeeChatSmsPort).sendRequest("나회원", "36기 서버", body, me, "01012341234", phone(worker));
    assertThat(histories()).containsExactly(body);
  }

  @Test
  @DisplayName("문자 발송에 실패하면 이력을 남기지 않는다")
  void rollsBackHistoryWhenSmsFails() throws Exception {
    doThrow(new SmsException(SmsFailure.SMS_SEND_FAILED))
        .when(coffeeChatSmsPort)
        .sendRequest(any(), any(), any(), any(), any(), any());

    sendRequest(worker, "\"content\":\"안녕하세요\"").andExpect(status().isInternalServerError());

    assertThat(histories()).isEmpty();
  }

  @Test
  @DisplayName("보낼 수 없는 제안은 문자를 보내지 않는다")
  void rejectsInvalidRequest() throws Exception {
    sendRequest(worker, "\"content\":\" \"").andExpect(status().isBadRequest());
    sendRequest(worker, "\"chipCodeList\":[\"INTERVIEW_PREPARATION\"]")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("선택할 수 없는 제안 칩입니다."));
    sendRequest(worker, "\"content\":\"" + "가".repeat(501) + "\"")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.data.valid_content").value("본문은 500자를 초과할 수 없습니다."));
    sendRequest(hidden, "\"content\":\"안녕하세요\"").andExpect(status().isNotFound());

    verifyNoInteractions(coffeeChatSmsPort);
    assertThat(histories()).isEmpty();
  }

  private ResultActions sendRequest(long receiverId, String fields) throws Exception {
    return mvc.perform(
        post(BASE)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                "{\"receiverId\":"
                    + receiverId
                    + ",\"senderPhone\":\"01012341234\","
                    + fields
                    + "}"));
  }

  private List<String> histories() {
    return jdbc.queryForList("SELECT request_content FROM coffee_chat_history", String.class);
  }

  private String phone(long userId) {
    return jdbc.queryForObject("SELECT phone FROM users WHERE id = ?", String.class, userId);
  }

  private long user(String name, String university) {
    jdbc.update(
        "INSERT INTO users (name, phone, auth_platform_id, auth_platform_type, university,"
            + " is_first_login, is_phone_blind, created_at, updated_at)"
            + " VALUES (?, ?, ?, 'GOOGLE', ?, false, false, ?, ?)",
        name,
        "010-" + name,
        name,
        university,
        now,
        now);
    return jdbc.queryForObject("SELECT id FROM users WHERE name = ?", Long.class, name);
  }

  private void activity(long userId, int generation, String part, boolean isSopt) {
    jdbc.update(
        "INSERT INTO user_activity_histories"
            + " (user_id, generation, part, role, is_sopt, created_at, updated_at)"
            + " VALUES (?, ?, ?, 'MEMBER', ?, ?, ?)",
        userId,
        generation,
        part,
        isSopt,
        now,
        now);
  }

  private void career(long userId, String companyName, String title, boolean isCurrent) {
    jdbc.update(
        "INSERT INTO user_careers (user_id, company_name, title, is_current, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        userId,
        companyName,
        title,
        isCurrent,
        now,
        now);
  }

  private void coffeeChat(
      long id,
      long memberId,
      boolean active,
      String career,
      String sections,
      String topicTypes,
      LocalDateTime createdAt) {
    jdbc.update(
        "INSERT INTO coffee_chat (id, member_id, is_coffee_chat_activate, career, introduction,"
            + " section, coffee_chat_bio, coffee_chat_topic_type, topic, meeting_type,"
            + " created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, '', ?, '제목', ?, '소개', 'ANYTHING', ?, ?)",
        id,
        memberId,
        active,
        career,
        sections,
        topicTypes,
        createdAt,
        now);
  }

  private void cleanUp() {
    TABLES.forEach(table -> jdbc.update("DELETE FROM " + table));
  }
}
