package org.sopt.makers.domain.admin.officialnotice.service;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 앱의 공지 상세. 알림함에서 noticeId가 있는 항목을 눌렀을 때 쓴다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppOfficialNoticeService {

  private final OfficialNoticeRepositoryPort noticeRepositoryPort;
  private final AlarmRepositoryPort alarmRepositoryPort;
  private final Clock clock;

  /**
   * 받은 사람만 볼 수 있다. 없음·삭제됨·발송 전·대상 아님은 모두 같은 404로 응답해 공지가 있는지조차 드러내지 않는다. 앱 알림함 기록 대신 발송
   * 대상(alarms.targets)으로 수신자를 확인한다(레거시와 같은 기준). 리마인드는 첫 발송의 대상을 그대로 쓰므로 첫 발송만 본다.
   */
  public OfficialNotice getReceivedNotice(long userId, long noticeId) {
    OfficialNotice notice =
        noticeRepositoryPort
            .findActiveById(noticeId)
            .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
    LocalDateTime now = LocalDateTime.now(clock);
    alarmRepositoryPort
        .findFirstSendByNoticeId(noticeId)
        .filter(alarm -> alarm.isSent(now))
        .filter(alarm -> alarm.target().includes(userId))
        .orElseThrow(() -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
    return notice;
  }
}
