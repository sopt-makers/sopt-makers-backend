package org.sopt.makers.domain.admin.officialnotice;

import org.sopt.makers.domain.admin.alarm.Alarm;

/** 공지와 그 첫 발송. 첫 발송은 공지당 하나다(alarms.notice_id 부분 UNIQUE). 리마인드 발송은 따로 집계한다. */
public record OfficialNoticeWithAlarm(OfficialNotice notice, Alarm alarm) {}
