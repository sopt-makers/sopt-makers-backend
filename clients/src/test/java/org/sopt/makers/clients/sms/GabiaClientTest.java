package org.sopt.makers.clients.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sopt.makers.clients.sms.exception.SmsException;
import org.sopt.makers.clients.sms.exception.SmsFailure;

class GabiaClientTest {

  private final MockWebServer server = new MockWebServer();
  private GabiaClient gabiaClient;

  @BeforeEach
  void setUp() throws IOException {
    server.start();
    HttpUrl serverUrl = server.url("/");
    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(
                chain -> chain.proceed(chain.request().newBuilder().url(serverUrl).build()))
            .build();
    gabiaClient =
        new GabiaClient(httpClient, new GabiaSmsProperty("sms-id", "api-key", "0200000000"));
    server.enqueue(new MockResponse().setBody("{\"access_token\":\"token\",\"expires_in\":3600}"));
  }

  @AfterEach
  void tearDown() throws IOException {
    server.shutdown();
  }

  @Test
  @DisplayName("문자에 쓸 수 없는 글자로 거절되면 재시도하지 않고 전용 에러로 알린다")
  void reportsUnsupportedCharacterWithoutRetry() {
    enqueueFailure(
        400, "{\"code\":\"not_supported_string_type\",\"message\":\"허용하지 않는 문자가 포함되어 있습니다.\"}");

    assertSendFails(SmsFailure.UNSUPPORTED_CHARACTER);

    assertThat(sendCount()).isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 500})
  @DisplayName("그 밖의 실패는 3번까지 시도한 뒤 발송 실패로 알린다")
  void retriesOtherFailures(int status) {
    for (int i = 0; i < 3; i++) {
      enqueueFailure(status, "{}");
    }

    assertSendFails(SmsFailure.SMS_SEND_FAILED);

    assertThat(sendCount()).isEqualTo(3);
  }

  private void assertSendFails(SmsFailure failure) {
    assertThatThrownBy(() -> gabiaClient.send("01000000000", "안녕하세요😀"))
        .isInstanceOfSatisfying(
            SmsException.class, e -> assertThat(e.getError()).isEqualTo(failure));
  }

  private int sendCount() {
    int tokenRequestCount = 1;
    return server.getRequestCount() - tokenRequestCount;
  }

  private void enqueueFailure(int status, String body) {
    server.enqueue(new MockResponse().setResponseCode(status).setBody(body));
  }
}
