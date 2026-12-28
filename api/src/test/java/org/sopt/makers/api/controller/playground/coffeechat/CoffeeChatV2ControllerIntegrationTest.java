package org.sopt.makers.api.controller.playground.coffeechat;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.common.security.authentication.CustomAuthentication;
import org.sopt.makers.domain.auth.port.OAuthAuthenticatorPort;
import org.sopt.makers.domain.auth.port.SmsSenderPort;
import org.sopt.makers.domain.auth.port.TokenIssuerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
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
