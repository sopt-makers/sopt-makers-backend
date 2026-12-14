package org.sopt.makers.storage.db.admin.querydsl;

import static java.util.Objects.nonNull;
import static org.sopt.makers.storage.db.admin.entity.QAlarmEntity.alarmEntity;
import static org.sopt.makers.storage.db.admin.entity.QOfficialNoticeEntity.officialNoticeEntity;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OfficialNoticeQuerydslRepositoryImpl implements OfficialNoticeQuerydslRepository {

  private final JPAQueryFactory queryFactory;

  @Override
  public List<OfficialNoticeWithAlarmRow> findAllWithAlarm(
      Integer generation, AlarmStatus status, LocalDateTime now, int page, int size) {
    return queryFactory
        .select(officialNoticeEntity, alarmEntity)
        .from(officialNoticeEntity)
        .join(alarmEntity)
        .on(firstSendOf())
        .where(
            officialNoticeEntity.deletedAt.isNull(),
            generationEq(generation),
            statusAt(status, now))
        .orderBy(officialNoticeEntity.createdAt.desc(), officialNoticeEntity.id.desc())
        .offset((long) page * size)
        .limit(size)
        .fetch()
        .stream()
        .map(
            tuple ->
                new OfficialNoticeWithAlarmRow(
                    tuple.get(officialNoticeEntity), tuple.get(alarmEntity)))
        .toList();
  }

  @Override
  public int countWithAlarm(Integer generation, AlarmStatus status, LocalDateTime now) {
    Long count =
        queryFactory
            .select(officialNoticeEntity.count())
            .from(officialNoticeEntity)
            .join(alarmEntity)
            .on(firstSendOf())
            .where(
                officialNoticeEntity.deletedAt.isNull(),
                generationEq(generation),
                statusAt(status, now))
            .fetchOne();
    return nonNull(count) ? Math.toIntExact(count) : 0;
  }

  /** 공지의 첫 발송. 리마인드 행까지 조인하면 공지가 리마인드 횟수만큼 중복된다. */
  private static BooleanExpression firstSendOf() {
    return alarmEntity.noticeId.eq(officialNoticeEntity.id).and(alarmEntity.isReminder.isFalse());
  }

  private BooleanExpression generationEq(Integer generation) {
    return nonNull(generation) ? alarmEntity.generation.eq(generation) : null;
  }

  /** {@code Alarm.statusAt(now)}과 같은 기준. 예약은 상태값이 아니라 예약 시각으로 나눈다. */
  private BooleanExpression statusAt(AlarmStatus status, LocalDateTime now) {
    if (status == null) {
      return null;
    }
    BooleanExpression notFailed = alarmEntity.status.ne(AlarmStatus.FAILED);
    BooleanExpression waitingToSend =
        alarmEntity.type.eq(AlarmType.RESERVED).and(alarmEntity.intendedAt.gt(now));
    return switch (status) {
      case SCHEDULED -> notFailed.and(waitingToSend);
      case COMPLETED -> notFailed.and(waitingToSend.not());
      case FAILED -> alarmEntity.status.eq(AlarmStatus.FAILED);
    };
  }
}
