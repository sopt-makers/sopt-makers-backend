package org.sopt.makers.clients.turnstile;

import static org.assertj.core.api.Assertions.*;

import java.util.Set;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.crew.meeting.exception.MeetingException;
import tools.jackson.databind.ObjectMapper;

class MeetingTurnstileAdapterTest {
  @Test
  void 신청용_토큰과_호스트를_모두_확인한다() throws Exception {
    try (var server = new MockWebServer()) {
      server.start();
      var adapter =
          new MeetingTurnstileAdapter(
              "secret",
              Set.of("crew-dev.sopt.org"),
              new ObjectMapper(),
              server.url("/siteverify").toString());
      String valid = "{\"success\":true,\"hostname\":\"crew-dev.sopt.org\",\"action\":\"apply\"}";
      for (String body :
          java.util.List.of(
              valid,
              valid.replace("apply", "login"),
              valid.replace("crew-dev", "other"),
              valid.replace("true", "false"))) {
        server.enqueue(new MockResponse().setBody(body));
        assertThat(adapter.verifyApply("token")).isEqualTo(body.equals(valid));
        assertThat(server.takeRequest().getBody().readUtf8())
            .isEqualTo("secret=secret&response=token");
      }
      server.enqueue(new MockResponse().setResponseCode(503));
      assertThatThrownBy(() -> adapter.verifyApply("token")).isInstanceOf(MeetingException.class);
    }
  }
}
