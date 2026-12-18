package org.sopt.makers.clients.config;

import java.time.Duration;
import org.sopt.makers.clients.alarm.AlarmProperty;
import org.sopt.makers.clients.crew.CrewMeetingClientProperty;
import org.sopt.makers.clients.dictionary.DictionaryProperty;
import org.sopt.makers.clients.eventbridge.EventBridgeProperty;
import org.sopt.makers.clients.s3.S3Property;
import org.sopt.makers.clients.slack.SlackProperties;
import org.sopt.makers.clients.sms.GabiaSmsProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties({
  OAuthProperty.class,
  GabiaSmsProperty.class,
  S3Property.class,
  AlarmProperty.class,
  EventBridgeProperty.class,
  SlackProperties.class,
  DictionaryProperty.class,
  CrewMeetingClientProperty.class
})
public class ClientsConfig {

  public static final String NOTIFICATION_REST_TEMPLATE = "notificationRestTemplate";

  /** push 알림 서버(API Gateway → Lambda) 연결 제한. 연결이 안 되면 요청이 나가지 않은 것이므로 짧게 끊는다. */
  private static final Duration NOTIFICATION_CONNECT_TIMEOUT = Duration.ofSeconds(5);

  /**
   * push 알림 서버 응답 제한. 정상 응답은 API Gateway가 29초 안에 돌려주므로(push 즉시 발송 실행 시간은 2026-11 실측 최대 28.5초) 그보다
   * 길게 둔다. 이 값이 끊는 것은 게이트웨이 응답조차 오지 않는 네트워크 단절뿐이다. 실행이 29초를 넘기면 API Gateway가 504를 주고 Lambda는 계속 돌아
   * 발송을 끝낼 수 있는데, 이 "보냈는데 실패로 보임"은 이 값으로 막을 수 없다. 타임아웃이 없으면 push가 응답하지 않을 때 요청과 트랜잭션이 끝없이 기다린다(공지
   * 리마인드는 첫 발송 행을, 플그 댓글 작성은 게시글 행을 잠근 채 push를 부른다).
   */
  private static final Duration NOTIFICATION_READ_TIMEOUT = Duration.ofSeconds(35);

  @Bean
  @Primary
  public RestTemplate restTemplate() {
    return new RestTemplate();
  }

  /** push 알림 서버 전용. 다른 외부 호출(크루 모임, 사전)은 기본 {@link #restTemplate()}을 그대로 쓴다. */
  @Bean(NOTIFICATION_REST_TEMPLATE)
  public RestTemplate notificationRestTemplate() {
    return restTemplateWithTimeouts(NOTIFICATION_CONNECT_TIMEOUT, NOTIFICATION_READ_TIMEOUT);
  }

  static RestTemplate restTemplateWithTimeouts(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(connectTimeout);
    requestFactory.setReadTimeout(readTimeout);
    return new RestTemplate(requestFactory);
  }

  @Bean
  public ObjectMapper objectMapper() {
    return new ObjectMapper();
  }
}
