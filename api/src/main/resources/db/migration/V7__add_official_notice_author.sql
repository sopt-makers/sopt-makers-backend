-- 공식 공지 작성자·수정자(admin.admin_id). 계정이 지워져도 공지는 남아야 해서 FK를 걸지 않는다. 이관한 공지는 레거시 값을 그대로 옮긴다(없으면 NULL).
ALTER TABLE official_notices ADD COLUMN created_by BIGINT;
ALTER TABLE official_notices ADD COLUMN updated_by BIGINT;
