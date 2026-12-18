package org.sopt.makers.clients.notification;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.UUID;
import org.sopt.makers.clients.alarm.AlarmProperty;
import org.sopt.makers.clients.config.ClientsConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * push 알림 서버 호출. 연결·응답 타임아웃이 있는 전용 RestTemplate을 쓴다({@link
 * ClientsConfig#notificationRestTemplate()}).
 */
@Component
public class NotificationHttpClient {

  private final RestTemplate restTemplate;
  private final AlarmProperty alarmProperty;

  public NotificationHttpClient(
      @Qualifier(ClientsConfig.NOTIFICATION_REST_TEMPLATE) RestTemplate restTemplate,
      AlarmProperty alarmProperty) {
    this.restTemplate = restTemplate;
    this.alarmProperty = alarmProperty;
  }

  public void send(String serviceName, String action, Object body) {
    send(serviceName, action, body, null);
  }

  public void send(String serviceName, String action, Object body, String platform) {
    restTemplate.postForEntity(
        alarmProperty.url(),
        new HttpEntity<>(body, buildHeaders(serviceName, action, platform)),
        Object.class);
  }

  private HttpHeaders buildHeaders(String serviceName, String action, String platform) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(new MediaType("application", "json", StandardCharsets.UTF_8));
    headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
    headers.add("x-api-key", alarmProperty.key());
    headers.add("action", action);
    headers.add("transactionId", UUID.randomUUID().toString());
    headers.add("service", serviceName);
    if (platform != null) {
      headers.add("platform", platform);
    }
    return headers;
  }
}
