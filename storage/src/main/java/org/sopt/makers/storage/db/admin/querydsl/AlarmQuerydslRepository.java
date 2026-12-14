package org.sopt.makers.storage.db.admin.querydsl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.storage.db.admin.entity.AlarmEntity;

public interface AlarmQuerydslRepository {

  List<AlarmEntity> findOrderByCreatedAt(
      Integer generation, AlarmStatus status, int page, int size);

  int count(Integer generation, AlarmStatus status);

  /** 공지별 리마인드 집계. 리마인드가 없는 공지는 결과에 없다. */
  Map<Long, NoticeReminderSummary> findReminderSummaries(Collection<Long> noticeIds);
}
