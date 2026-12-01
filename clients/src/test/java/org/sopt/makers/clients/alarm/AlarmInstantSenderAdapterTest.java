package org.sopt.makers.clients.alarm;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.clients.notification.NotificationHttpClient;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.springframework.web.client.RestTemplate;

class AlarmInstantSenderAdapterTest {

  private MockWebServer pushServer;
  private AlarmInstantSenderAdapter adapter;

  @BeforeEach
  void setUp() throws Exception {
    pushServer = new MockWebServer();
    pushServer.start();
    String baseUrl = pushServer.url("/").toString().replaceAll("/$", "");
    AlarmProperty property = new AlarmProperty(baseUrl, "test-key", "arn", "operation", "app");
    adapter =
        new AlarmInstantSenderAdapter(
            new NotificationHttpClient(new RestTemplate(), property), property);
  }

  @AfterEach
  void tearDown() throws Exception {
    pushServer.shutdown();
  }

  @Test
  @DisplayName("공식 공지 발송은 noticeId를 숫자로 싣는다")
  void includesNoticeId() throws Exception {
    pushServer.enqueue(new MockResponse().setResponseCode(200));

    adapter.send(alarm(AlarmCategory.OFFICIAL_NOTICE, 7L));

    RecordedRequest request = pushServer.takeRequest();
    assertThat(request.getHeader("action")).isEqualTo("send");
    assertThat(request.getBody().readUtf8())
        .contains("\"noticeId\":7")
        .contains("\"category\":\"OFFICIAL_NOTICE\"")
        .contains("\"userIds\":[\"1\"]");
  }

  @Test
  @DisplayName("일반 알림 발송에는 noticeId 필드가 없다")
  void omitsNoticeIdForGeneralAlarm() throws Exception {
    pushServer.enqueue(new MockResponse().setResponseCode(200));

    adapter.send(alarm(AlarmCategory.NOTICE, null));

    assertThat(pushServer.takeRequest().getBody().readUtf8()).doesNotContain("noticeId");
  }

  private static Alarm alarm(AlarmCategory category, Long noticeId) {
    return new Alarm(
        null,
        AlarmStatus.COMPLETED,
        AlarmType.INSTANT,
        AlarmTarget.partialForCsv(37, List.of("1")),
        AlarmContent.withoutLink("제목", "본문", category),
        LocalDateTime.of(2030, 1, 1, 10, 0),
        null,
        null,
        noticeId);
  }
}
