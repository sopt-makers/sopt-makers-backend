package org.sopt.makers.storage.db.admin.adapter;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmRepositoryPort;
import org.sopt.makers.storage.db.admin.entity.AlarmEntity;
import org.sopt.makers.storage.db.admin.repository.AlarmJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlarmRepositoryAdapter implements AlarmRepositoryPort {

  private final AlarmJpaRepository alarmJpaRepository;

  @Override
  @Transactional
  public Alarm save(Alarm alarm) {
    AlarmEntity entity =
        alarm.id() != null
            ? alarmJpaRepository
                .findById(alarm.id())
                .map(
                    e -> {
                      e.apply(alarm);
                      return e;
                    })
                .orElseThrow(() -> new AlarmException(AlarmFailure.NOT_FOUND_ALARM))
            : AlarmEntity.from(alarm);
    // 공지 발송은 저장 직후 외부 호출(push, EventBridge)을 한다. 그 전에 DB에 반영해 둔다.
    return alarmJpaRepository.saveAndFlush(entity).toDomain();
  }

  @Override
  public Optional<Alarm> findById(long id) {
    return alarmJpaRepository.findById(id).map(AlarmEntity::toDomain);
  }

  /** 잠금은 호출한 트랜잭션이 끝날 때 풀린다. 트랜잭션 밖에서 부르면 바로 풀리므로 막는다. */
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Alarm> findByIdForUpdate(long id) {
    return alarmJpaRepository.findByIdForUpdate(id).map(AlarmEntity::toDomain);
  }

  @Override
  public Optional<Alarm> findFirstSendByNoticeId(long noticeId) {
    return alarmJpaRepository.findByNoticeIdAndIsReminderFalse(noticeId).map(AlarmEntity::toDomain);
  }

  /** 잠금은 호출한 트랜잭션이 끝날 때 풀린다. 트랜잭션 밖에서 부르면 바로 풀리므로 막는다. */
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Alarm> findFirstSendByNoticeIdForUpdate(long noticeId) {
    return alarmJpaRepository.findByNoticeIdForUpdate(noticeId).map(AlarmEntity::toDomain);
  }

  @Override
  public Map<Long, NoticeReminderSummary> findReminderSummaries(Collection<Long> noticeIds) {
    if (noticeIds.isEmpty()) {
      return Map.of();
    }
    return alarmJpaRepository.findReminderSummaries(noticeIds);
  }

  @Override
  public List<Alarm> findAllOrdered(Integer generation, AlarmStatus status, int page, int size) {
    return alarmJpaRepository.findOrderByCreatedAt(generation, status, page, size).stream()
        .map(AlarmEntity::toDomain)
        .toList();
  }

  @Override
  public int count(Integer generation, AlarmStatus status) {
    return alarmJpaRepository.count(generation, status);
  }

  @Override
  @Transactional
  public void delete(Alarm alarm) {
    alarmJpaRepository.findById(alarm.id()).ifPresent(alarmJpaRepository::delete);
    alarmJpaRepository.flush();
  }
}
