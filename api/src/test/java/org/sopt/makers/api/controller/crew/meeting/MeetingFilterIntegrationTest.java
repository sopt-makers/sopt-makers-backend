package org.sopt.makers.api.controller.crew.meeting;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.Test;
import org.sopt.makers.core.pagination.PageQuery;
import org.sopt.makers.domain.auth.port.OAuthAuthenticatorPort;
import org.sopt.makers.domain.auth.port.SmsSenderPort;
import org.sopt.makers.domain.auth.port.TokenIssuerPort;
import org.sopt.makers.domain.crew.meeting.*;
import org.sopt.makers.domain.crew.meeting.port.MeetingRepositoryPort;
import org.sopt.makers.domain.crew.meeting.tag.MeetingKeywordType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MeetingFilterIntegrationTest {
  @MockitoBean OAuthAuthenticatorPort oAuthAuthenticatorPort;
  @MockitoBean TokenIssuerPort tokenIssuerPort;
  @MockitoBean SmsSenderPort smsSenderPort;
  @MockitoBean OkHttpClient gabiaOkHttpClient;

  @Autowired JdbcTemplate jdbc;
  @Autowired MeetingRepositoryPort meetings;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry properties) {
    String url = System.getenv("DINING_TEST_DB_URL");
    if (url != null) {
      properties.add("spring.datasource.url", () -> url);
      properties.add("spring.datasource.username", () -> System.getenv("DINING_TEST_DB_USER"));
      properties.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
      properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
      properties.add("spring.flyway.enabled", () -> "true");
      properties.add("spring.flyway.schemas", () -> "dining_test");
      properties.add("spring.flyway.default-schema", () -> "dining_test");
    }
  }

  private final LocalDateTime now = LocalDateTime.of(2026, 12, 1, 12, 0);

  @Test
  void 필터를_페이지와_전체_건수에_동일하게_적용한다() {
    insert("STUDY", "WEB", "HOBBY", 39, true, -1);
    insert("EVENT", "SERVER", "STUDY", 39, true, 1);
    insert("EVENT", "SERVER", "FOOD", 39, true, -1);
    insert("STUDY", "ANDROID", "HOBBY", 39, true, -1);
    insert("STUDY", "WEB", "HOBBY", 38, true, -1);
    insert("STUDY", "WEB", "HOBBY", 39, false, -1);
    insert("STUDY", "WEB", "HOBBY", 39, true, -5);
    insert("LECTURE", "WEB", "HOBBY", 39, true, -1);
    var condition =
        new MeetingSearchCondition(
            "filter160",
            List.of(MeetingCategory.STUDY, MeetingCategory.EVENT),
            List.of(MeetingStatus.APPLY_ABLE, MeetingStatus.BEFORE_START),
            List.of(MeetingKeywordType.HOBBY, MeetingKeywordType.STUDY),
            List.of(MeetingJoinablePart.WEB, MeetingJoinablePart.SERVER),
            39,
            now);
    var page = meetings.search(condition, new PageQuery(1, 1));
    assertThat(page.totalElements()).isEqualTo(2);
    assertThat(page.content()).hasSize(1);
    assertThat(page.hasNext()).isTrue();
    assertThat(meetings.search(condition, new PageQuery(2, 1)).content().getFirst().id())
        .isNotEqualTo(page.content().getFirst().id());
  }

  private void insert(
      String category, String part, String keyword, int generation, boolean only, int start) {
    jdbc.update(
        """
INSERT INTO meeting(title,category,image_urls,start_date,end_date,capacity,description,is_mentor_needed,can_join_only_active_generation,created_generation,target_active_generation,joinable_parts,is_date_modified,is_joinable_parts_modified,created_at,updated_at)
VALUES ('filter160',?,'[]',?,?,10,'test',false,?,39,?,?,false,false,?,?)
""",
        category,
        now.plusDays(start),
        now.plusDays(start + 3),
        only,
        generation,
        "[\"" + part + "\"]",
        now,
        now);
    Long id =
        jdbc.queryForObject("select max(id) from meeting where title='filter160'", Long.class);
    jdbc.update(
        "insert into tag(tag_type,meeting_id,welcome_message_types,meeting_keyword_types,created_at,updated_at) values ('MEETING',?,'[]',?,?,?)",
        id,
        "[\"" + keyword + "\"]",
        now,
        now);
  }
}
