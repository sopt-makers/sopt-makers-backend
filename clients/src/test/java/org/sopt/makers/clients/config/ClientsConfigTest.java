package org.sopt.makers.clients.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class ClientsConfigTest {

  @Test
  @DisplayName("응답하지 않는 서버는 응답 제한 시간이 지나면 끊는다")
  void timesOutSilentServer() throws Exception {
    try (ServerSocket silentServer = new ServerSocket(0)) {
      RestTemplate restTemplate =
          ClientsConfig.restTemplateWithTimeouts(Duration.ofSeconds(1), Duration.ofMillis(200));

      assertThatThrownBy(
              () ->
                  restTemplate.postForEntity(
                      "http://localhost:" + silentServer.getLocalPort(), "{}", Object.class))
          .isInstanceOf(ResourceAccessException.class)
          .hasMessageContaining("timed out");
    }
  }
}
