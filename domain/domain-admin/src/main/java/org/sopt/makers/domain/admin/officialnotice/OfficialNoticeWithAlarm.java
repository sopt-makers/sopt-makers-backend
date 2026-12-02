package org.sopt.makers.domain.admin.officialnotice;

import org.sopt.makers.domain.admin.alarm.Alarm;

/** 공지와 그 발송 정보. 공지 하나에 발송 하나다(alarms.notice_id 부분 UNIQUE). */
public record OfficialNoticeWithAlarm(OfficialNotice notice, Alarm alarm) {}
