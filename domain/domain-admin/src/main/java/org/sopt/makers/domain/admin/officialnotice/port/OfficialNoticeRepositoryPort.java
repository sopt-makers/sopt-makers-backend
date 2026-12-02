package org.sopt.makers.domain.admin.officialnotice.port;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.OfficialNoticeWithAlarm;

public interface OfficialNoticeRepositoryPort {

  /** 저장하고 바로 DB에 반영한다. 뒤이은 외부 호출(push, EventBridge) 전에 이미지까지 들어가 있어야 한다. */
  OfficialNotice save(OfficialNotice notice);

  /** 삭제되지 않은 공지만 찾는다. */
  Optional<OfficialNotice> findActiveById(long id);

  /** 삭제되지 않은 공지를 발송 정보와 함께 최신순으로 조회한다. 상태 필터는 {@code Alarm.statusAt(now)}와 같은 기준이다. */
  List<OfficialNoticeWithAlarm> findAllWithAlarm(
      Integer generation, AlarmStatus status, LocalDateTime now, int page, int size);

  int count(Integer generation, AlarmStatus status, LocalDateTime now);
}
