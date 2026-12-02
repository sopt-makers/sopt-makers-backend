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

  Optional<AlarmEntity> findByNoticeId(Long noticeId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from AlarmEntity a where a.noticeId = :noticeId")
  Optional<AlarmEntity> findByNoticeIdForUpdate(@Param("noticeId") Long noticeId);
}
