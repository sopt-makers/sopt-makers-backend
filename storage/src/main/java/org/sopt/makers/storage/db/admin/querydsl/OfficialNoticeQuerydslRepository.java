package org.sopt.makers.storage.db.admin.querydsl;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.storage.db.admin.entity.AlarmEntity;
import org.sopt.makers.storage.db.admin.entity.OfficialNoticeEntity;

public interface OfficialNoticeQuerydslRepository {

  List<OfficialNoticeWithAlarmRow> findAllWithAlarm(
      Integer generation, AlarmStatus status, LocalDateTime now, int page, int size);

  int countWithAlarm(Integer generation, AlarmStatus status, LocalDateTime now);

  record OfficialNoticeWithAlarmRow(OfficialNoticeEntity notice, AlarmEntity alarm) {}
}
