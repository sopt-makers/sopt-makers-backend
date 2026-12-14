package org.sopt.makers.domain.admin.alarm;

import java.time.LocalDateTime;

/**
 * 공지 하나의 리마인드 발송 집계.
 *
 * @param count 리마인드 횟수
 * @param lastRemindedAt 마지막 리마인드 시각(리마인드 행 intended_at의 최댓값). 리마인드가 없으면 null
 */
public record NoticeReminderSummary(long count, LocalDateTime lastRemindedAt) {

  public static final NoticeReminderSummary NONE = new NoticeReminderSummary(0, null);
}
