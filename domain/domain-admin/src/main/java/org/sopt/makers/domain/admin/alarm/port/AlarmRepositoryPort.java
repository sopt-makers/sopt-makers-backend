package org.sopt.makers.domain.admin.alarm.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;

public interface AlarmRepositoryPort {

  Alarm save(Alarm alarm);

  Optional<Alarm> findById(long id);

  Optional<Alarm> findByNoticeId(long noticeId);

  /**
   * 공지의 발송 정보를 쓰기 잠금으로 읽는다. 같은 공지를 동시에 수정·삭제하면 뒤 요청이 앞 요청의 커밋을 기다린 뒤 바뀐 값을 읽는다. 그러지 않으면 둘 다 옛 예약
   * 시각을 기준으로 예약을 바꿔, 예약이 두 개 남을 수 있다.
   */
  Optional<Alarm> findByNoticeIdForUpdate(long noticeId);

  /** 일반 알림만 조회한다. 공식 공지의 발송(noticeId 있음)은 공지 목록에서 다룬다. */
  List<Alarm> findAllOrdered(Integer generation, AlarmStatus status, int page, int size);

  int count(Integer generation, AlarmStatus status);

  void delete(Alarm alarm);
}
