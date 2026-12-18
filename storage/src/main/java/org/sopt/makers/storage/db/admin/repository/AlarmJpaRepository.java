package org.sopt.makers.storage.db.admin.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.sopt.makers.storage.db.admin.entity.AlarmEntity;
import org.sopt.makers.storage.db.admin.querydsl.AlarmQuerydslRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlarmJpaRepository
    extends JpaRepository<AlarmEntity, Long>, AlarmQuerydslRepository {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from AlarmEntity a where a.id = :id")
  Optional<AlarmEntity> findByIdForUpdate(@Param("id") Long id);

  /** 공지의 첫 발송. 리마인드 발송은 같은 공지에 여러 행이 있어 뺀다. */
  Optional<AlarmEntity> findByNoticeIdAndIsReminderFalse(Long noticeId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from AlarmEntity a where a.noticeId = :noticeId and a.isReminder = false")
  Optional<AlarmEntity> findByNoticeIdForUpdate(@Param("noticeId") Long noticeId);
}
