package org.sopt.makers.storage.db.admin.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.NoticeReminderSummary;
import org.sopt.makers.storage.support.AdminJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = AdminJpaTestConfig.class)
@Import(AlarmRepositoryAdapter.class)
class AlarmRepositoryAdapterTest {

  private static final LocalDateTime AT = LocalDateTime.of(2030, 1, 1, 10, 0);
  private static final AlarmContent NOTICE_PUSH =
      AlarmContent.withoutLink("공지", "본문", AlarmCategory.OFFICIAL_NOTICE);

  @Autowired private TestEntityManager entityManager;
  @Autowired private AlarmRepositoryAdapter adapter;

  @Test
  @DisplayName("일반 알림 목록과 개수에서는 공지 발송을 뺀다")
  void listExcludesNoticeAlarms() {
    adapter.save(Alarm.scheduled(AlarmTarget.all(37), NOTICE_PUSH, AT).withNoticeId(7L));
    Alarm general =
        adapter.save(
            Alarm.instant(
                AlarmTarget.all(37), AlarmContent.withoutLink("일반", "본문", AlarmCategory.NOTICE)));
    clear();

    assertThat(adapter.findAllOrdered(null, null, 0, 20))
        .extracting(Alarm::id)
        .containsExactly(general.id());
    assertThat(adapter.count(null, null)).isEqualTo(1);
  }

  @Test
  @DisplayName("공지 ID로 발송 정보를 찾는다")
  void findsByNoticeId() {
    Alarm saved =
        adapter.save(Alarm.scheduled(AlarmTarget.all(37), NOTICE_PUSH, AT).withNoticeId(7L));
    clear();

    assertThat(adapter.findFirstSendByNoticeId(7L))
        .get()
        .extracting(Alarm::id)
        .isEqualTo(saved.id());
    assertThat(adapter.findFirstSendByNoticeId(8L)).isEmpty();
  }

  @Test
  @DisplayName("저장된 예약의 푸시 문구와 시각 변경을 반영하고, 공지 연결은 그대로 둔다")
  void savesRescheduledAlarm() {
    Alarm saved =
        adapter.save(Alarm.scheduled(AlarmTarget.all(37), NOTICE_PUSH, AT).withNoticeId(7L));
    clear();

    adapter.save(
        saved.reschedule(
            AlarmContent.withoutLink("새 제목", "새 본문", AlarmCategory.OFFICIAL_NOTICE),
            AT.plusHours(1)));
    clear();

    Alarm found = adapter.findFirstSendByNoticeId(7L).orElseThrow();
    assertThat(found.content().title()).isEqualTo("새 제목");
    assertThat(found.intendedAt()).isEqualTo(AT.plusHours(1));
    assertThat(found.noticeId()).isEqualTo(7L);
  }

  @Test
  @DisplayName("리마인드는 공지별 횟수와 마지막 시각으로 집계하고, 리마인드가 없는 공지는 결과에 없다")
  void summarizesReminders() {
    Alarm first =
        adapter.save(
            Alarm.instant(AlarmTarget.partialForCsv(37, List.of("1", "2")), NOTICE_PUSH)
                .withNoticeId(7L));
    adapter.save(Alarm.scheduled(AlarmTarget.all(37), NOTICE_PUSH, AT).withNoticeId(8L));
    adapter.save(Alarm.noticeReminder(first, NOTICE_PUSH, AT));
    adapter.save(Alarm.noticeReminder(first, NOTICE_PUSH, AT.plusHours(2)));
    clear();

    Map<Long, NoticeReminderSummary> summaries = adapter.findReminderSummaries(List.of(7L, 8L));
    assertThat(summaries).containsOnlyKeys(7L);
    assertThat(summaries.get(7L)).isEqualTo(new NoticeReminderSummary(2, AT.plusHours(2)));
    assertThat(adapter.findReminderSummaries(List.of())).isEmpty();
  }

  @Test
  @DisplayName("알림을 잠금 조회로 찾고, 실패로 바꾼 상태를 저장한다")
  void savesFailedAlarm() {
    Alarm saved =
        adapter.save(Alarm.scheduled(AlarmTarget.all(37), NOTICE_PUSH, AT).withNoticeId(7L));
    clear();

    adapter.save(adapter.findByIdForUpdate(saved.id()).orElseThrow().fail());
    clear();

    assertThat(adapter.findById(saved.id()).orElseThrow().status()).isEqualTo(AlarmStatus.FAILED);
    assertThat(adapter.findByIdForUpdate(saved.id() + 100)).isEmpty();
  }

  private void clear() {
    entityManager.flush();
    entityManager.clear();
  }
}
