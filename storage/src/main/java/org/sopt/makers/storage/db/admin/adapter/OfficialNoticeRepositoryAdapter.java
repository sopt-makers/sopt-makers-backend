package org.sopt.makers.storage.db.admin.adapter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.OfficialNoticeWithAlarm;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeException;
import org.sopt.makers.domain.admin.officialnotice.exception.OfficialNoticeFailure;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeRepositoryPort;
import org.sopt.makers.storage.db.admin.entity.OfficialNoticeEntity;
import org.sopt.makers.storage.db.admin.repository.OfficialNoticeJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OfficialNoticeRepositoryAdapter implements OfficialNoticeRepositoryPort {

  private final OfficialNoticeJpaRepository noticeJpaRepository;

  @Override
  @Transactional
  public OfficialNotice save(OfficialNotice notice) {
    OfficialNoticeEntity entity =
        notice.id() == null
            ? OfficialNoticeEntity.from(notice)
            : noticeJpaRepository
                .findById(notice.id())
                .map(
                    found -> {
                      found.apply(notice);
                      return found;
                    })
                .orElseThrow(
                    () -> new OfficialNoticeException(OfficialNoticeFailure.NOT_FOUND_NOTICE));
    // official_notice_images(@ElementCollection)는 flush 때 들어간다. 외부 호출 전에 반영해 둔다.
    return noticeJpaRepository.saveAndFlush(entity).toDomain();
  }

  @Override
  public Optional<OfficialNotice> findActiveById(long id) {
    return noticeJpaRepository.findByIdAndDeletedAtIsNull(id).map(OfficialNoticeEntity::toDomain);
  }

  @Override
  public List<OfficialNoticeWithAlarm> findAllWithAlarm(
      Integer generation, AlarmStatus status, LocalDateTime now, int page, int size) {
    return noticeJpaRepository.findAllWithAlarm(generation, status, now, page, size).stream()
        .map(row -> new OfficialNoticeWithAlarm(row.notice().toDomain(), row.alarm().toDomain()))
        .toList();
  }

  @Override
  public int count(Integer generation, AlarmStatus status, LocalDateTime now) {
    return noticeJpaRepository.countWithAlarm(generation, status, now);
  }
}
