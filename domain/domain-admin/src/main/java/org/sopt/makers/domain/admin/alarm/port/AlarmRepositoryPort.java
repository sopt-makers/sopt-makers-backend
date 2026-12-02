package org.sopt.makers.domain.admin.alarm.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;

public interface AlarmRepositoryPort {

  Alarm save(Alarm alarm);

  Optional<Alarm> findById(long id);

  Optional<Alarm> findByNoticeId(long noticeId);

  /** 일반 알림만 조회한다. 공식 공지의 발송(noticeId 있음)은 공지 목록에서 다룬다. */
  List<Alarm> findAllOrdered(Integer generation, AlarmStatus status, int page, int size);

  int count(Integer generation, AlarmStatus status);

  void delete(Alarm alarm);
}
