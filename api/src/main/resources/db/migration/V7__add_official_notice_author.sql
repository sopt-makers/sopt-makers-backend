-- 공식 공지 작성자·수정자(admin.admin_id). 작성자를 기록하기 전에 만든 공지는 NULL.
-- FK를 걸지 않는다. 레거시 notices에서 옮길 값에는 관리자가 아닌 id가 섞일 수 있고(레거시 어드민 경로에 권한 검사가 없었다),
-- admin id를 보존해 옮길지는 이관 때 정한다.
ALTER TABLE official_notices ADD COLUMN created_by BIGINT;
ALTER TABLE official_notices ADD COLUMN updated_by BIGINT;
