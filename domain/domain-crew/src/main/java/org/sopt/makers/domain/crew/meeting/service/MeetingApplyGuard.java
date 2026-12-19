package org.sopt.makers.domain.crew.meeting.service;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.crew.meeting.exception.MeetingException;
import org.sopt.makers.domain.crew.meeting.exception.MeetingFailure;
import org.sopt.makers.domain.crew.meeting.port.MeetingTurnstilePort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MeetingApplyGuard {
  private final MeetingTurnstilePort turnstile;

  public void validate(String token) {
    if (token == null
        || token.isBlank()
        || token.length() > 2048
        || !turnstile.verifyApply(token)) {
      throw new MeetingException(MeetingFailure.CAPTCHA_FAILED);
    }
  }
}
