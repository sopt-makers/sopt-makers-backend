package org.sopt.makers.storage.db.admin.repository;

import java.util.Optional;
import org.sopt.makers.storage.db.admin.entity.OfficialNoticeEntity;
import org.sopt.makers.storage.db.admin.querydsl.OfficialNoticeQuerydslRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficialNoticeJpaRepository
    extends JpaRepository<OfficialNoticeEntity, Long>, OfficialNoticeQuerydslRepository {

  Optional<OfficialNoticeEntity> findByIdAndDeletedAtIsNull(Long id);
}
