package org.sopt.makers.clients.turnstile;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import org.sopt.makers.domain.crew.meeting.exception.MeetingException;
import org.sopt.makers.domain.crew.meeting.exception.MeetingFailure;
import org.sopt.makers.domain.crew.meeting.port.MeetingTurnstilePort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class MeetingTurnstileAdapter implements MeetingTurnstilePort {
  private final String secret;
  private final Set<String> hosts;
  private final String endpoint;
  private final ObjectMapper mapper;
  private final OkHttpClient client =
      new OkHttpClient.Builder()
          .connectTimeout(1, TimeUnit.SECONDS)
          .callTimeout(2, TimeUnit.SECONDS)
          .followRedirects(false)
          .retryOnConnectionFailure(false)
          .build();

  @Autowired
  public MeetingTurnstileAdapter(
      @Value("${turnstile.secret:}") String secret,
      @Value("${turnstile.hostnames:playground.sopt.org}") Set<String> hosts,
      ObjectMapper mapper) {
    this(secret, hosts, mapper, "https://challenges.cloudflare.com/turnstile/v0/siteverify");
  }

  MeetingTurnstileAdapter(String secret, Set<String> hosts, ObjectMapper mapper, String endpoint) {
    this.secret = secret;
    this.hosts = hosts;
    this.mapper = mapper;
    this.endpoint = endpoint;
  }

  @Override
  public boolean verifyApply(String token) {
    if (secret.isBlank() || hosts.isEmpty())
      throw new MeetingException(MeetingFailure.CAPTCHA_UNAVAILABLE);
    var form = new FormBody.Builder().add("secret", secret).add("response", token).build();
    var request = new Request.Builder().url(endpoint).post(form).build();
    try (var response = client.newCall(request).execute()) {
      if (!response.isSuccessful() || response.body() == null)
        throw new MeetingException(MeetingFailure.CAPTCHA_UNAVAILABLE);
      var result = mapper.readTree(response.body().string());
      return result.path("success").isBoolean()
          && result.path("success").asBoolean()
          && "apply".equals(result.path("action").asString(""))
          && hosts.contains(result.path("hostname").asString(""));
    } catch (IOException | JacksonException ex) {
      throw new MeetingException(MeetingFailure.CAPTCHA_UNAVAILABLE);
    }
  }
}
