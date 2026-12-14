package org.sopt.makers.storage.db.admin.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.officialnotice.OfficialNotice;
import org.sopt.makers.domain.admin.officialnotice.OfficialNoticeWithAlarm;
import org.sopt.makers.storage.support.AdminJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = AdminJpaTestConfig.class)
@Import({OfficialNoticeRepositoryAdapter.class, AlarmRepositoryAdapter.class})
class OfficialNoticeRepositoryAdapterTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final AlarmContent PUSH =
      AlarmContent.withoutLink("제목", "본문", AlarmCategory.OFFICIAL_NOTICE);

  @Autowired private TestEntityManager entityManager;
  @Autowired private OfficialNoticeRepositoryAdapter noticeAdapter;
  @Autowired private AlarmRepositoryAdapter alarmAdapter;

  @Test
  @DisplayName("이미지를 순서대로 저장하고, 통째로 바꾸면 새 순서로 읽힌다")
  void savesImagesInOrder() {
    OfficialNotice saved = noticeAdapter.save(notice(List.of("a.png", "b.png", "c.png")));
    clear();

    OfficialNotice found = noticeAdapter.findActiveById(saved.id()).orElseThrow();
    assertThat(found.imageUrls()).containsExactly("a.png", "b.png", "c.png");
    entityManager
        .getEntityManager()
        .createNativeQuery("update official_notices set updated_at = ?1 where id = ?2")
        .setParameter(1, NOW.minusYears(10))
        .setParameter(2, saved.id())
        .executeUpdate();
    clear();

    // 이미지만 바꾼다. 공지 행의 다른 값이 그대로여도 수정 시각은 갱신돼야 한다.
    noticeAdapter.save(
        noticeAdapter
            .findActiveById(saved.id())
            .orElseThrow()
            .update("제목", "본문", AlarmLinkType.NONE, null, List.of("c.png", "d.png"), 2L, NOW));
    clear();

    OfficialNotice updated = noticeAdapter.findActiveById(saved.id()).orElseThrow();
    assertThat(updated.imageUrls()).containsExactly("c.png", "d.png");
    assertThat(updated.updatedAt()).isAfter(NOW.minusYears(10));
    Number displayOrderMin =
        (Number)
            entityManager
                .getEntityManager()
                .createNativeQuery(
                    "select min(display_order) from official_notice_images where notice_id = ?1")
                .setParameter(1, saved.id())
                .getSingleResult();
    assertThat(displayOrderMin.intValue()).isEqualTo(1);
  }

  @Test
  @DisplayName("삭제된 공지는 찾지 않고 목록에서도 빠진다")
  void excludesDeleted() {
    OfficialNotice saved = noticeAdapter.save(notice(List.of()));
    alarmAdapter.save(Alarm.instant(AlarmTarget.all(37), PUSH).withNoticeId(saved.id()));
    noticeAdapter.save(saved.delete(NOW));
    clear();

    assertThat(noticeAdapter.findActiveById(saved.id())).isEmpty();
    assertThat(noticeAdapter.findAllWithAlarm(null, null, NOW, 0, 20)).isEmpty();
    assertThat(noticeAdapter.count(null, null, NOW)).isZero();
  }

  @Test
  @DisplayName("목록의 상태 필터는 예약 시각으로 나누고, 기수로 거른다")
  void filtersByStatusAt() {
    long waiting = saveReserved(37, NOW.plusHours(1));
    long passed = saveReserved(37, NOW.minusMinutes(1));
    saveReserved(36, NOW.plusHours(1));
    clear();

    assertThat(ids(noticeAdapter.findAllWithAlarm(37, AlarmStatus.SCHEDULED, NOW, 0, 20)))
        .containsExactly(waiting);
    assertThat(ids(noticeAdapter.findAllWithAlarm(37, AlarmStatus.COMPLETED, NOW, 0, 20)))
        .containsExactly(passed);
    assertThat(noticeAdapter.count(null, AlarmStatus.SCHEDULED, NOW)).isEqualTo(2);
  }

  @Test
  @DisplayName("공지 수정·삭제가 쓰는 잠금 조회도 같은 발송 정보를 돌려준다")
  void findsAlarmForUpdate() {
    long noticeId = saveReserved(37, NOW.plusHours(1));
    clear();

    assertThat(alarmAdapter.findFirstSendByNoticeIdForUpdate(noticeId))
        .get()
        .extracting(Alarm::noticeId)
        .isEqualTo(noticeId);
    assertThat(alarmAdapter.findFirstSendByNoticeIdForUpdate(noticeId + 100)).isEmpty();
  }

  @Test
  @DisplayName("목록·개수와 첫 발송 조회(잠금 포함)는 리마인드 행을 보지 않는다")
  void ignoresReminders() {
    long noticeId = saveReserved(37, NOW.minusHours(1));
    Alarm firstSend = alarmAdapter.findFirstSendByNoticeId(noticeId).orElseThrow();
    alarmAdapter.save(Alarm.noticeReminder(firstSend, PUSH, NOW.minusMinutes(30)));
    alarmAdapter.save(Alarm.noticeReminder(firstSend, PUSH, NOW.minusMinutes(10)));
    clear();

    assertThat(ids(noticeAdapter.findAllWithAlarm(null, null, NOW, 0, 20)))
        .containsExactly(noticeId);
    assertThat(noticeAdapter.count(null, null, NOW)).isEqualTo(1);
    assertThat(alarmAdapter.findFirstSendByNoticeId(noticeId))
        .get()
        .extracting(Alarm::id)
        .isEqualTo(firstSend.id());
    assertThat(alarmAdapter.findFirstSendByNoticeIdForUpdate(noticeId))
        .get()
        .extracting(Alarm::id)
        .isEqualTo(firstSend.id());
  }

  private long saveReserved(int generation, LocalDateTime intendedAt) {
    OfficialNotice saved = noticeAdapter.save(notice(List.of()));
    alarmAdapter.save(
        Alarm.scheduled(AlarmTarget.all(generation), PUSH, intendedAt).withNoticeId(saved.id()));
    return saved.id();
  }

  private static List<Long> ids(List<OfficialNoticeWithAlarm> rows) {
    return rows.stream().map(row -> row.notice().id()).toList();
  }

  @Test
  @DisplayName("작성자는 처음 값으로 남고, 수정하면 수정자만 바뀐다")
  void savesAuthors() {
    OfficialNotice saved = noticeAdapter.save(notice(List.of()));
    clear();

    OfficialNotice found = noticeAdapter.findActiveById(saved.id()).orElseThrow();
    assertThat(found.createdBy()).isEqualTo(1L);
    assertThat(found.updatedBy()).isEqualTo(1L);

    noticeAdapter.save(found.update("새 제목", "본문", AlarmLinkType.NONE, null, List.of(), 2L, NOW));
    clear();

    OfficialNotice updated = noticeAdapter.findActiveById(saved.id()).orElseThrow();
    assertThat(updated.createdBy()).isEqualTo(1L);
    assertThat(updated.updatedBy()).isEqualTo(2L);
  }

  private static OfficialNotice notice(List<String> imageUrls) {
    return OfficialNotice.create("제목", "본문", AlarmLinkType.NONE, null, imageUrls, 1L);
  }

  private void clear() {
    entityManager.flush();
    entityManager.clear();
  }
}
