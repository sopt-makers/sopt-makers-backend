ALTER TABLE app_notifications ADD COLUMN notice_id BIGINT;

CREATE INDEX idx_app_notifications_notice_id ON app_notifications (notice_id) WHERE notice_id IS NOT NULL;
