-- 솝모담 답변 공개 마감 시각. NULL 이면 공개 마감이 없다.
ALTER TABLE sopmodam_round ADD COLUMN reveal_end_at TIMESTAMP;
