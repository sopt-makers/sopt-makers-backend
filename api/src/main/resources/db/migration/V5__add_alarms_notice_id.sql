-- 공식 공지의 발송이면 공지 ID, 일반 알림이면 NULL.
ALTER TABLE alarms ADD COLUMN notice_id BIGINT;

-- 공식 공지 하나에 발송 하나.
CREATE UNIQUE INDEX uk_alarms_notice_id ON alarms (notice_id) WHERE notice_id IS NOT NULL;
