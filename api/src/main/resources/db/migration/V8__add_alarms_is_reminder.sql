-- 공식 공지 리마인드. 같은 공지에 발송 행을 더 쌓는다. 첫 발송(is_reminder = FALSE)만 공지당 하나다.
-- 레거시 운영 alarms에 is_reminder가 있으면(레거시 2차 DDL을 운영에 적용한 경우) 값을 그대로 옮긴다. 빠뜨리면 리마인드 행이 모두
-- 첫 발송이 되어 아래 인덱스에 걸린다. 컬럼이 없으면 리마인드가 없었으므로 기본값(FALSE)으로 들어간다.
ALTER TABLE alarms ADD COLUMN is_reminder BOOLEAN NOT NULL DEFAULT FALSE;

DROP INDEX uk_alarms_notice_id;
CREATE UNIQUE INDEX uk_alarms_notice_id ON alarms (notice_id) WHERE notice_id IS NOT NULL AND is_reminder = FALSE;
