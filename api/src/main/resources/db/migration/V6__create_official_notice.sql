-- 임원진 공식 공지. 레거시 operation의 notices와 같은 구조다(크루의 notice 테이블과 다르다).
-- 다른 테이블과 같이 ALWAYS로 만든다. 이관 때는 OVERRIDING SYSTEM VALUE로 ID를 보존해 넣고, 시퀀스를 최대 id 뒤로 맞춘다.
CREATE TABLE official_notices
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    title      VARCHAR(255) NOT NULL,
    content    TEXT         NOT NULL,
    link_type  VARCHAR(10)  NOT NULL,
    link_path  TEXT,
    deleted_at TIMESTAMP,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

-- 공지에 딸린 이미지. 별도 ID 없이 (공지, 순서)가 PK다. display_order는 1부터.
CREATE TABLE official_notice_images
(
    notice_id     BIGINT  NOT NULL REFERENCES official_notices (id),
    display_order INTEGER NOT NULL,
    url           TEXT    NOT NULL,
    PRIMARY KEY (notice_id, display_order)
);
