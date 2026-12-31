-- ============================================================
-- 독립 테이블 (FK 없음)
-- ============================================================

CREATE TABLE admin
(
    admin_id     BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    email        VARCHAR(255) NOT NULL,
    password     VARCHAR(255),
    name         VARCHAR(255),
    account_type VARCHAR(50),
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    PRIMARY KEY (admin_id),
    CONSTRAINT uq_admin_email UNIQUE (email)
);

CREATE TABLE generation
(
    id                   INT          NOT NULL,
    name                 VARCHAR(50)  NOT NULL,
    header_image         VARCHAR(500) NOT NULL,
    recruit_header_image VARCHAR(500) NOT NULL,
    home_header_image    VARCHAR(500) NOT NULL,
    dark_mode_key_color  VARCHAR(7),
    dark_mode_text_color VARCHAR(5),
    light_mode_key_color VARCHAR(7),
    light_mode_text_color VARCHAR(5),
    PRIMARY KEY (id)
);

CREATE TABLE executive_member
(
    id                BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id     INT          NOT NULL,
    role              VARCHAR(50)  NOT NULL,
    name              VARCHAR(50)  NOT NULL,
    affiliation       VARCHAR(100) NOT NULL,
    introduction      VARCHAR(500) NOT NULL,
    profile_image_url VARCHAR(500) NOT NULL,
    sns_email         VARCHAR(100),
    sns_linkedin      VARCHAR(200),
    sns_github        VARCHAR(200),
    sns_behance       VARCHAR(200),
    PRIMARY KEY (id)
);

CREATE TABLE recruitment
(
    id                      BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id           INT         NOT NULL,
    recruit_type            VARCHAR(10) NOT NULL,
    application_start_time  VARCHAR(50),
    application_end_time    VARCHAR(50),
    application_result_time VARCHAR(50),
    interview_start_time    VARCHAR(50),
    interview_end_time      VARCHAR(50),
    final_result_time       VARCHAR(50),
    PRIMARY KEY (id)
);

CREATE TABLE activity_schedule
(
    id            BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id INT          NOT NULL,
    name          VARCHAR(100) NOT NULL,
    start_date    DATE         NOT NULL,
    end_date      DATE,
    PRIMARY KEY (id)
);

CREATE TABLE part_type
(
    id            BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id INT           NOT NULL,
    part_type     VARCHAR(20)   NOT NULL,
    description   VARCHAR(1000) NOT NULL,
    curriculums   TEXT          NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE recruit_part_introduction
(
    id                      BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id           INT           NOT NULL,
    part                    VARCHAR(20)   NOT NULL,
    introduction_content    VARCHAR(2000) NOT NULL,
    introduction_preference VARCHAR(1000) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE core_value
(
    id                 BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation_id      INT          NOT NULL,
    value              VARCHAR(50)  NOT NULL,
    description        VARCHAR(500) NOT NULL,
    detail_description VARCHAR(100) NOT NULL,
    image_url          VARCHAR(500) NOT NULL,
    display_order      INT          NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE faq
(
    id        BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    category  VARCHAR(20) NOT NULL,
    questions TEXT        NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE main_news
(
    type VARCHAR(20) NOT NULL CHECK (type IN ('BLOG', 'INSTAGRAM', 'OTHER')),
    instagram_post_id VARCHAR(255) UNIQUE,
    published_at TIMESTAMP WITH TIME ZONE,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    id         INT          NOT NULL GENERATED ALWAYS AS IDENTITY,
    image      VARCHAR(255) NOT NULL,
    title      VARCHAR(255) NOT NULL,
    link       VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE homepage_review
(
    type VARCHAR(20) NOT NULL DEFAULT 'ACTIVITY',
    id          BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    title       VARCHAR(255) NOT NULL,
    content     VARCHAR(200) NOT NULL,
    author_info VARCHAR(255) NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE review
(
    id                      BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    title                   VARCHAR(1000) NOT NULL,
    description             VARCHAR(2000) NOT NULL,
    thumbnail_url           VARCHAR(500),
    platform                VARCHAR(50)   NOT NULL,
    author                  VARCHAR(20)   NOT NULL,
    author_profile_image_url VARCHAR(500),
    generation              INT           NOT NULL,
    part                    VARCHAR(20)   NOT NULL,
    category                VARCHAR(20)   NOT NULL,
    subject                 TEXT          NOT NULL,
    url                     VARCHAR(500)  NOT NULL,
    created_at              TIMESTAMP     NOT NULL,
    updated_at              TIMESTAMP     NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE notification
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    email      VARCHAR(255) NOT NULL,
    generation INT          NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE sopt_story
(
    id             BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    title          VARCHAR(100) NOT NULL,
    description    VARCHAR(600) NOT NULL,
    thumbnail_url  VARCHAR(500),
    sopt_story_url VARCHAR(500) NOT NULL,
    like_count     INT          NOT NULL,
    created_at     TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE alarms
(
    id          BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    status      VARCHAR(20)  NOT NULL,
    type        VARCHAR(20)  NOT NULL,
    action      VARCHAR(20)  NOT NULL,
    part        VARCHAR(20)  NOT NULL,
    target_type VARCHAR(20)  NOT NULL,
    generation  INT,
    targets     TEXT,
    category    VARCHAR(20)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    content     TEXT,
    link_path   TEXT,
    link_type   VARCHAR(10)  NOT NULL,
    intended_at TIMESTAMP,
    send_at     TIMESTAMP,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE banners
(
    id               BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    location         VARCHAR(50) NOT NULL,
    content_type     VARCHAR(50) NOT NULL,
    publisher        VARCHAR(255) NOT NULL,
    link             VARCHAR(255),
    pc_image_key     VARCHAR(255),
    mobile_image_key VARCHAR(255),
    start_date       DATE        NOT NULL,
    end_date         DATE        NOT NULL,
    created_at       TIMESTAMP   NOT NULL,
    updated_at       TIMESTAMP   NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE schedules
(
    schedule_id BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    start_date  TIMESTAMP,
    end_date    TIMESTAMP,
    attribute   VARCHAR(50),
    title       VARCHAR(255),
    created_at  TIMESTAMP   NOT NULL,
    updated_at  TIMESTAMP   NOT NULL,
    PRIMARY KEY (schedule_id)
);

CREATE TABLE phone_verifications
(
    id          BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    name        VARCHAR(255),
    phone       VARCHAR(255) NOT NULL,
    code        VARCHAR(255) NOT NULL,
    type        VARCHAR(50)  NOT NULL,
    is_verified BOOLEAN      NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE lectures
(
    lecture_id BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    name       VARCHAR(255),
    part       VARCHAR(50),
    generation INT,
    place      VARCHAR(255),
    start_date TIMESTAMP,
    end_date   TIMESTAMP,
    attribute  VARCHAR(50),
    status     VARCHAR(50),
    created_at TIMESTAMP   NOT NULL,
    updated_at TIMESTAMP   NOT NULL,
    PRIMARY KEY (lecture_id)
);

CREATE TABLE users
(
    id                        BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    name                      VARCHAR(255) NOT NULL,
    phone                     VARCHAR(255) NOT NULL,
    email                     VARCHAR(255),
    birthday                  DATE,
    auth_platform_id          VARCHAR(255) NOT NULL,
    profile_image             VARCHAR(255),
    is_first_login            BOOLEAN      NOT NULL DEFAULT TRUE,
    auth_platform_type        VARCHAR(50)  NOT NULL,
    address                   VARCHAR(255),
    university                VARCHAR(255),
    major                     VARCHAR(255),
    introduction              VARCHAR(255),
    mbti                      VARCHAR(10),
    mbti_description          VARCHAR(255),
    soju_capacity             DOUBLE PRECISION,
    interest                  VARCHAR(255),
    is_pour_sauce_lover       BOOLEAN,
    is_hard_peach_lover       BOOLEAN,
    is_mint_choco_lover       BOOLEAN,
    is_red_bean_fish_bread_lover BOOLEAN,
    is_soju_lover             BOOLEAN,
    is_rice_tteok_lover       BOOLEAN,
    ideal_type                VARCHAR(255),
    self_introduction         VARCHAR(255),
    skill                     VARCHAR(255),
    allow_official            BOOLEAN,
    is_phone_blind            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at                TIMESTAMP    NOT NULL,
    updated_at                TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_auth_platform_id_and_auth_platform_type UNIQUE (auth_platform_id, auth_platform_type)
);

CREATE TABLE user_register_infos
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    name       VARCHAR(255) NOT NULL,
    phone      VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    birthday   DATE         NOT NULL,
    generation INT,
    part       VARCHAR(50)  NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE activity_review
(
    id         BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id    BIGINT    NOT NULL,
    content    TEXT      NOT NULL,
    generation INT       NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id)
);

-- ============================================================
-- FK 참조 테이블
-- ============================================================

CREATE TABLE sub_lectures
(
    sub_lecture_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    lecture_id     BIGINT    NOT NULL,
    round          INT,
    start_at       TIMESTAMP,
    code           VARCHAR(255),
    created_at     TIMESTAMP NOT NULL,
    updated_at     TIMESTAMP NOT NULL,
    PRIMARY KEY (sub_lecture_id),
    CONSTRAINT uq_sub_lectures_lecture_round UNIQUE (lecture_id, round),
    CONSTRAINT fk_sub_lectures_lecture FOREIGN KEY (lecture_id) REFERENCES lectures (lecture_id)
);

CREATE TABLE attendances
(
    attendance_id BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id       BIGINT      NOT NULL,
    lecture_id    BIGINT      NOT NULL,
    status        VARCHAR(50),
    created_at    TIMESTAMP   NOT NULL,
    updated_at    TIMESTAMP   NOT NULL,
    PRIMARY KEY (attendance_id),
    CONSTRAINT fk_attendances_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_attendances_lecture FOREIGN KEY (lecture_id) REFERENCES lectures (lecture_id)
);

CREATE TABLE sub_attendances
(
    sub_attendance_id BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    attendance_id     BIGINT      NOT NULL,
    sub_lecture_id    BIGINT      NOT NULL,
    status            VARCHAR(50),
    attended_at       TIMESTAMP,
    created_at        TIMESTAMP   NOT NULL,
    updated_at        TIMESTAMP   NOT NULL,
    PRIMARY KEY (sub_attendance_id),
    CONSTRAINT fk_sub_attendances_attendance FOREIGN KEY (attendance_id) REFERENCES attendances (attendance_id),
    CONSTRAINT fk_sub_attendances_sub_lecture FOREIGN KEY (sub_lecture_id) REFERENCES sub_lectures (sub_lecture_id)
);

CREATE TABLE sopt_story_like
(
    id           BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    sopt_story_id BIGINT     NOT NULL,
    ip           VARCHAR(45) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sopt_story_like_ip UNIQUE (sopt_story_id, ip),
    CONSTRAINT fk_sopt_story_like_story FOREIGN KEY (sopt_story_id) REFERENCES sopt_story (id)
);

CREATE TABLE user_activity_histories
(
    id               BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id          BIGINT      NOT NULL,
    generation       INT,
    team             VARCHAR(50),
    part             VARCHAR(50) NOT NULL,
    role             VARCHAR(50) NOT NULL,
    is_sopt          BOOLEAN     NOT NULL,
    attendance_score FLOAT,
    created_at       TIMESTAMP   NOT NULL,
    updated_at       TIMESTAMP   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_id_and_generation UNIQUE (user_id, generation, is_sopt),
    CONSTRAINT fk_user_activity_histories_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE user_careers
(
    id           BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id      BIGINT,
    company_name VARCHAR(255),
    title        VARCHAR(255),
    start_date   VARCHAR(50),
    end_date     VARCHAR(50),
    is_current   BOOLEAN,
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_user_careers_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE user_links
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id    BIGINT,
    title      VARCHAR(255),
    url        VARCHAR(255),
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_user_links_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE user_work_preferences
(
    id                  BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id             BIGINT      NOT NULL,
    ideation_style      VARCHAR(50),
    work_time           VARCHAR(50),
    communication_style VARCHAR(50),
    work_place          VARCHAR(50),
    feedback_style      VARCHAR(50),
    created_at          TIMESTAMP   NOT NULL,
    updated_at          TIMESTAMP   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_user_work_preferences_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE category
(
    category_id    BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    code           VARCHAR(20) NOT NULL,
    category_group VARCHAR(20) NOT NULL,
    name           VARCHAR(255),
    content        VARCHAR(500),
    has_all        BOOLEAN,
    has_blind      BOOLEAN,
    has_question   BOOLEAN,
    is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
    parent         BIGINT,
    display_order  INT,
    PRIMARY KEY (category_id),
    CONSTRAINT uk_category_code UNIQUE (code),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent) REFERENCES category (category_id)
);

CREATE TABLE anonymous_nickname
(
    anonymous_nickname_id BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    nickname               VARCHAR(255) NOT NULL,
    PRIMARY KEY (anonymous_nickname_id)
);

CREATE TABLE anonymous_profile_image
(
    id        BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    image_url VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE anonymous_profile
(
    anonymous_profile_id       BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id                    BIGINT    NOT NULL,
    post_id                    BIGINT    NOT NULL,
    anonymous_nickname_id      BIGINT    NOT NULL,
    anonymous_profile_image_id BIGINT    NOT NULL,
    created_at                 TIMESTAMP NOT NULL,
    updated_at                 TIMESTAMP NOT NULL,
    PRIMARY KEY (anonymous_profile_id),
    CONSTRAINT uk_anonymous_profile_user_post UNIQUE (user_id, post_id),
    CONSTRAINT fk_anonymous_profile_nickname FOREIGN KEY (anonymous_nickname_id) REFERENCES anonymous_nickname (anonymous_nickname_id)
);

CREATE TABLE community_post
(
    id                    BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    writer_id             BIGINT       NOT NULL,
    category_id           BIGINT       NOT NULL,
    title                 VARCHAR(255),
    content               TEXT         NOT NULL,
    hits                  INT          NOT NULL DEFAULT 0,
    images                TEXT[],
    is_question           BOOLEAN      NOT NULL,
    is_blind_writer       BOOLEAN      NOT NULL,
    is_reported           BOOLEAN      NOT NULL DEFAULT FALSE,
    is_hot                BOOLEAN      NOT NULL DEFAULT FALSE,
    sopticle_url          VARCHAR(500),
    anonymous_profile_id  BIGINT,
    created_at            TIMESTAMP    NOT NULL,
    updated_at            TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_community_post_writer FOREIGN KEY (writer_id) REFERENCES users (id),
    CONSTRAINT fk_community_post_category FOREIGN KEY (category_id) REFERENCES category (category_id),
    CONSTRAINT fk_community_post_anonymous_profile FOREIGN KEY (anonymous_profile_id) REFERENCES anonymous_profile (anonymous_profile_id)
);

-- anonymous_profile 이관 시점에는 community_post가 없어 FK 없이 post_id 컬럼만 유지했다. 이제 community_post가 생성되었으므로 FK를 완성한다.
ALTER TABLE anonymous_profile
    ADD CONSTRAINT fk_anonymous_profile_post FOREIGN KEY (post_id) REFERENCES community_post (id);

CREATE TABLE community_post_like
(
    community_post_like_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id                 BIGINT    NOT NULL,
    post_id                 BIGINT    NOT NULL,
    created_at               TIMESTAMP NOT NULL,
    updated_at               TIMESTAMP NOT NULL,
    PRIMARY KEY (community_post_like_id),
    CONSTRAINT fk_community_post_like_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_community_post_like_post FOREIGN KEY (post_id) REFERENCES community_post (id)
);

CREATE TABLE deleted_community_post
(
    id               BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    writer_id        BIGINT,
    category_id      BIGINT,
    title            VARCHAR(255),
    content          VARCHAR(10000),
    hits             INT,
    images           TEXT[],
    is_question      BOOLEAN,
    is_blind_writer  BOOLEAN,
    is_reported      BOOLEAN,
    deleted_at       TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_deleted_community_post_writer FOREIGN KEY (writer_id) REFERENCES users (id)
);

CREATE TABLE report_post
(
    id           BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    post_id      BIGINT    NOT NULL,
    reporter_id  BIGINT    NOT NULL,
    created_at   TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_report_post_post FOREIGN KEY (post_id) REFERENCES community_post (id),
    CONSTRAINT fk_report_post_reporter FOREIGN KEY (reporter_id) REFERENCES users (id)
);

CREATE TABLE community_comment
(
    id                   BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    content              TEXT      NOT NULL,
    post_id              BIGINT    NOT NULL,
    writer_id            BIGINT    NOT NULL,
    parent_comment_id    BIGINT,
    is_blind_writer      BOOLEAN   NOT NULL,
    is_reported          BOOLEAN   NOT NULL DEFAULT FALSE,
    is_deleted           BOOLEAN   NOT NULL DEFAULT FALSE,
    anonymous_profile_id BIGINT,
    created_at           TIMESTAMP NOT NULL,
    updated_at           TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_community_comment_post FOREIGN KEY (post_id) REFERENCES community_post (id),
    CONSTRAINT fk_community_comment_writer FOREIGN KEY (writer_id) REFERENCES users (id),
    CONSTRAINT fk_community_comment_parent FOREIGN KEY (parent_comment_id) REFERENCES community_comment (id),
    CONSTRAINT fk_community_comment_anonymous_profile FOREIGN KEY (anonymous_profile_id) REFERENCES anonymous_profile (anonymous_profile_id)
);

CREATE TABLE community_comment_like
(
    community_comment_like_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id                    BIGINT    NOT NULL,
    comment_id                  BIGINT    NOT NULL,
    created_at                  TIMESTAMP NOT NULL,
    updated_at                  TIMESTAMP NOT NULL,
    PRIMARY KEY (community_comment_like_id),
    CONSTRAINT uk_comment_like_user_comment UNIQUE (user_id, comment_id),
    CONSTRAINT fk_community_comment_like_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_community_comment_like_comment FOREIGN KEY (comment_id) REFERENCES community_comment (id)
);

CREATE TABLE deleted_community_comment
(
    id                BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    content           VARCHAR(10000),
    post_id           BIGINT,
    writer_id         BIGINT,
    parent_comment_id BIGINT,
    is_blind_writer   BOOLEAN,
    is_reported       BOOLEAN,
    deleted_at        TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_deleted_community_comment_writer FOREIGN KEY (writer_id) REFERENCES users (id)
);

CREATE TABLE report_comment
(
    id          BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    comment_id  BIGINT    NOT NULL,
    reporter_id BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_report_comment_comment FOREIGN KEY (comment_id) REFERENCES community_comment (id),
    CONSTRAINT fk_report_comment_reporter FOREIGN KEY (reporter_id) REFERENCES users (id)
);

-- created_at/updated_at는 레거시 vote/vote_option/vote_selection 원본 스키마에는 없던 컬럼이라
-- 레거시 운영 데이터 이관 시 값이 없을 수 있으므로 NOT NULL을 걸지 않는다. 애플리케이션에서 신규 생성하는
-- row는 BaseEntity(@CreatedDate/@LastModifiedDate)가 항상 값을 채운다.
CREATE TABLE vote
(
    id                  BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    post_id             BIGINT    NOT NULL,
    is_multiple_options BOOLEAN   NOT NULL,
    created_at          TIMESTAMP,
    updated_at          TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_vote_post UNIQUE (post_id),
    CONSTRAINT fk_vote_post FOREIGN KEY (post_id) REFERENCES community_post (id)
);

CREATE TABLE vote_option
(
    id         BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    vote_id    BIGINT      NOT NULL,
    content    VARCHAR(40) NOT NULL,
    vote_count INT         NOT NULL DEFAULT 0,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_vote_option_vote FOREIGN KEY (vote_id) REFERENCES vote (id)
);

CREATE TABLE vote_selection
(
    id             BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id        BIGINT    NOT NULL,
    vote_option_id BIGINT    NOT NULL,
    created_at     TIMESTAMP,
    updated_at     TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_vote_selection_user_option UNIQUE (user_id, vote_option_id),
    CONSTRAINT fk_vote_selection_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_vote_selection_option FOREIGN KEY (vote_option_id) REFERENCES vote_option (id)
);

-- 솝트 리포트: member/user 연관관계는 FK 없이 순수 BIGINT(userId)로 디커플링한다.
CREATE TABLE sopt_report_stats
(
    id           BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    template_key VARCHAR(255) NOT NULL,
    data         JSON         NOT NULL,
    category     VARCHAR(50),
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sopt_report_stats_template_key UNIQUE (template_key)
);

-- Amplitude 분석 파이프라인이 적재하는 원시 이벤트 테이블. 컬럼명은 외부 적재 규격을 그대로 따른다.
CREATE TABLE amplitude_event_raw_data
(
    "$insert_id"                             VARCHAR(255) NOT NULL,
    user_id                                  VARCHAR(255),
    event_type                               VARCHAR(255),
    event_time                               VARCHAR(255),
    "event_properties_[Amplitude] Page Path" VARCHAR(255),
    PRIMARY KEY ("$insert_id")
);

CREATE TABLE word_chain_gameroom
(
    id              BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    start_word      VARCHAR(255),
    created_at      TIMESTAMP NOT NULL,
    created_user_id BIGINT,
    PRIMARY KEY (id)
);

CREATE TABLE word
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id    BIGINT       NOT NULL,
    word       VARCHAR(255) NOT NULL,
    room_id    BIGINT       NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE word_chain_game_winner
(
    id      BIGINT NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id BIGINT NOT NULL,
    score   INT,
    room_id BIGINT NOT NULL,
    PRIMARY KEY (id)
);

-- ============================================================
-- Member(Ask/Relation/TL) 도메인 마이그레이션 (Step M-1)
-- Playground 소유 테이블만 생성한다. domain-user 소유 테이블(users, member_career,
-- member_links 등)은 이미 위에서 생성되었으므로 여기서 재생성하지 않는다.
-- 내부 Java 모델명은 Ask 통일 규칙을 따르되(UserAsk 등), 물리 테이블/컬럼명은
-- 레거시 운영 스키마를 그대로 보존한다.
-- ============================================================

CREATE TABLE member_question
(
    question_id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    receiver_id                BIGINT    NOT NULL,
    asker_id                   BIGINT,
    content                    TEXT      NOT NULL,
    is_anonymous               BOOLEAN   NOT NULL,
    anonymous_nickname_id      BIGINT,
    anonymous_profile_image_id BIGINT,
    is_reported                BOOLEAN   NOT NULL DEFAULT FALSE,
    created_at                 TIMESTAMP NOT NULL,
    updated_at                 TIMESTAMP NOT NULL,
    PRIMARY KEY (question_id),
    CONSTRAINT fk_member_question_receiver FOREIGN KEY (receiver_id) REFERENCES users (id),
    CONSTRAINT fk_member_question_asker FOREIGN KEY (asker_id) REFERENCES users (id),
    CONSTRAINT fk_member_question_anonymous_nickname FOREIGN KEY (anonymous_nickname_id) REFERENCES anonymous_nickname (anonymous_nickname_id),
    CONSTRAINT fk_member_question_anonymous_profile_image FOREIGN KEY (anonymous_profile_image_id) REFERENCES anonymous_profile_image (id)
);

CREATE TABLE member_answer
(
    answer_id   BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    question_id BIGINT    NOT NULL,
    content     TEXT      NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (answer_id),
    CONSTRAINT uk_member_answer_question UNIQUE (question_id),
    CONSTRAINT fk_member_answer_question FOREIGN KEY (question_id) REFERENCES member_question (question_id)
);

CREATE TABLE question_reaction
(
    reaction_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    question_id BIGINT    NOT NULL,
    member_id   BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (reaction_id),
    CONSTRAINT uk_question_reaction_question_member UNIQUE (question_id, member_id),
    CONSTRAINT fk_question_reaction_question FOREIGN KEY (question_id) REFERENCES member_question (question_id),
    CONSTRAINT fk_question_reaction_member FOREIGN KEY (member_id) REFERENCES users (id)
);

CREATE TABLE answer_reaction
(
    reaction_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    answer_id   BIGINT    NOT NULL,
    member_id   BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (reaction_id),
    CONSTRAINT uk_answer_reaction_answer_member UNIQUE (answer_id, member_id),
    CONSTRAINT fk_answer_reaction_answer FOREIGN KEY (answer_id) REFERENCES member_answer (answer_id),
    CONSTRAINT fk_answer_reaction_member FOREIGN KEY (member_id) REFERENCES users (id)
);

CREATE TABLE question_report
(
    report_id   BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    question_id BIGINT    NOT NULL,
    reporter_id BIGINT    NOT NULL,
    reason      VARCHAR(255),
    created_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (report_id),
    CONSTRAINT fk_question_report_question FOREIGN KEY (question_id) REFERENCES member_question (question_id),
    CONSTRAINT fk_question_report_reporter FOREIGN KEY (reporter_id) REFERENCES users (id)
);

CREATE TABLE member_block
(
    id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    blocker_id        BIGINT    NOT NULL,
    blocked_member_id BIGINT    NOT NULL,
    is_blocked        BOOLEAN   NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_member_block_blocker FOREIGN KEY (blocker_id) REFERENCES users (id),
    CONSTRAINT fk_member_block_blocked_member FOREIGN KEY (blocked_member_id) REFERENCES users (id)
);

CREATE TABLE member_report
(
    id                 BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    reporter_id        BIGINT    NOT NULL,
    reported_member_id BIGINT    NOT NULL,
    reason             TEXT,
    created_at         TIMESTAMP NOT NULL,
    updated_at         TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_member_report_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT fk_member_report_reported_member FOREIGN KEY (reported_member_id) REFERENCES users (id)
);

CREATE TABLE appjam_tl_members
(
    id                BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    member_id         BIGINT        NOT NULL,
    tl_generation     INT           NOT NULL,
    service_type      VARCHAR(50)   NOT NULL,
    self_introduction VARCHAR(2048) NOT NULL,
    competition_data  VARCHAR(2048) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_appjam_tl_members_member FOREIGN KEY (member_id) REFERENCES users (id)
);

CREATE TABLE coffee_chat
(
    id                     BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    is_coffee_chat_activate BOOLEAN      NOT NULL DEFAULT TRUE,
    career                 VARCHAR(50)   NOT NULL,
    introduction           VARCHAR(200),
    section                VARCHAR(500)  NOT NULL,
    coffee_chat_bio        VARCHAR(40)   NOT NULL,
    coffee_chat_topic_type VARCHAR(500)  NOT NULL,
    topic                  VARCHAR(1000) NOT NULL,
    meeting_type           VARCHAR(50)   NOT NULL,
    guideline              VARCHAR(1000),
    member_id              BIGINT        NOT NULL,
    created_at             TIMESTAMP     NOT NULL,
    updated_at             TIMESTAMP     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_coffee_chat_member UNIQUE (member_id),
    CONSTRAINT fk_coffee_chat_member FOREIGN KEY (member_id) REFERENCES users (id)
);

CREATE TABLE coffee_chat_history
(
    id              BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    receiver_id     BIGINT    NOT NULL,
    sender_id       BIGINT    NOT NULL,
    request_content TEXT,
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_coffee_chat_history_receiver FOREIGN KEY (receiver_id) REFERENCES users (id),
    CONSTRAINT fk_coffee_chat_history_sender FOREIGN KEY (sender_id) REFERENCES users (id)
);

CREATE TABLE user_activity_check
(
    id                   BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id              BIGINT    NOT NULL,
    edit_activities_able BOOLEAN   NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMP NOT NULL,
    updated_at           TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_activity_check_user UNIQUE (user_id),
    CONSTRAINT fk_user_activity_check_user FOREIGN KEY (user_id) REFERENCES users (id)
);

-- ============================================================
-- Crew 도메인
-- ============================================================

CREATE TABLE advertisement
(
    id                              INTEGER      NOT NULL GENERATED ALWAYS AS IDENTITY,
    advertisement_desktop_image_url VARCHAR(255) NOT NULL,
    advertisement_mobile_image_url  VARCHAR(255) NOT NULL,
    advertisement_link              VARCHAR(255),
    calendar_image_url              VARCHAR(255),
    title_prefix                    VARCHAR(255),
    title_highlight                 VARCHAR(255),
    title_suffix                    VARCHAR(255),
    sub_title                       VARCHAR(255),
    advertisement_category          VARCHAR(255) NOT NULL,
    priority                        BIGINT       NOT NULL,
    advertisement_start_date        TIMESTAMP    NOT NULL,
    advertisement_end_date          TIMESTAMP    NOT NULL,
    is_sponsored_content            BOOLEAN      NOT NULL,
    is_display                      BOOLEAN      NOT NULL,
    event_type                      VARCHAR(255),
    target_generation               VARCHAR(255) NOT NULL,
    created_at                      TIMESTAMP    NOT NULL,
    updated_at                      TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE property
(
    id           BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    property_key VARCHAR(255) NOT NULL,
    properties   TEXT         NOT NULL,
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_property_key UNIQUE (property_key)
);

CREATE TABLE notice
(
    id                BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    title             VARCHAR(255) NOT NULL,
    sub_title         VARCHAR(255) NOT NULL,
    contents          TEXT         NOT NULL,
    created_date      TIMESTAMP    NOT NULL,
    expose_start_date TIMESTAMP    NOT NULL,
    expose_end_date   TIMESTAMP    NOT NULL,
    created_at        TIMESTAMP    NOT NULL,
    updated_at        TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE slack_message_template
(
    template_cd      VARCHAR(255) NOT NULL,
    template_content TEXT,
    PRIMARY KEY (template_cd)
);

CREATE TABLE makers_user_slack
(
    id                        BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    username                  VARCHAR(255) NOT NULL,
    user_slack_id             VARCHAR(255) NOT NULL,
    team                      VARCHAR(255) NOT NULL,
    generation                INTEGER      NOT NULL,
    call_emoji                VARCHAR(255) NOT NULL,
    slack_message_template_cd VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE meeting_demand
(
    id                     BIGINT        NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id                BIGINT        NOT NULL,
    short_intro            VARCHAR(30)   NOT NULL,
    expectation            VARCHAR(1000) NOT NULL,
    status                 VARCHAR(20)   NOT NULL,
    anonymous_nickname     VARCHAR(30)   NOT NULL,
    anonymous_image_number INTEGER       NOT NULL,
    meeting_keyword_types  TEXT          NOT NULL,
    join_info              TEXT,
    wait_count             INTEGER       NOT NULL DEFAULT 0,
    comment_count          INTEGER       NOT NULL DEFAULT 0,
    created_at             TIMESTAMP     NOT NULL,
    updated_at             TIMESTAMP     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_demand_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_keyword_preference
(
    user_id       BIGINT    NOT NULL,
    keyword_types TEXT      NOT NULL,
    created_at    TIMESTAMP NOT NULL,
    updated_at    TIMESTAMP NOT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_meeting_keyword_preference_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting
(
    id                              BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_id               BIGINT,
    title                           VARCHAR(255) NOT NULL,
    sub_title                       VARCHAR(255),
    category                        VARCHAR(50)  NOT NULL,
    image_urls                      TEXT         NOT NULL,
    start_date                      TIMESTAMP    NOT NULL,
    end_date                        TIMESTAMP    NOT NULL,
    capacity                        INTEGER      NOT NULL,
    description                     TEXT         NOT NULL,
    process_description             TEXT,
    activity_start_date             TIMESTAMP,
    activity_end_date               TIMESTAMP,
    leader_description              TEXT,
    note                            TEXT,
    is_mentor_needed                BOOLEAN      NOT NULL,
    can_join_only_active_generation BOOLEAN      NOT NULL,
    join_info                       TEXT,
    created_generation              INTEGER      NOT NULL,
    target_active_generation        INTEGER,
    joinable_parts                  TEXT,
    dining_ended_at                 TIMESTAMP,
    is_date_modified                BOOLEAN NOT NULL DEFAULT FALSE,
    is_joinable_parts_modified      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at                      TIMESTAMP    NOT NULL,
    updated_at                      TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_member
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_id BIGINT       NOT NULL,
    user_id    BIGINT       NOT NULL,
    role       VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_member_meeting_user
        UNIQUE (meeting_id, user_id),
    CONSTRAINT fk_meeting_member_meeting
        FOREIGN KEY (meeting_id) REFERENCES meeting (id),
    CONSTRAINT fk_meeting_member_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE apply
(
    id           BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    type         VARCHAR(255) NOT NULL,
    meeting_id   BIGINT       NOT NULL,
    user_id      BIGINT       NOT NULL,
    content      TEXT,
    applied_date TIMESTAMP    NOT NULL,
    status       VARCHAR(255) NOT NULL,
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_apply_meeting_user
        UNIQUE (meeting_id, user_id),
    CONSTRAINT fk_apply_meeting
        FOREIGN KEY (meeting_id) REFERENCES meeting (id),
    CONSTRAINT fk_apply_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE flash
(
    id                  BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    leader_user_id      BIGINT       NOT NULL,
    meeting_id          BIGINT       NOT NULL,
    title               VARCHAR(30)  NOT NULL,
    description         VARCHAR(500) NOT NULL,
    timing_type         VARCHAR(30)  NOT NULL,
    start_date          TIMESTAMP    NOT NULL,
    end_date            TIMESTAMP    NOT NULL,
    activity_start_date TIMESTAMP    NOT NULL,
    activity_end_date   TIMESTAMP    NOT NULL,
    place_type          VARCHAR(30)  NOT NULL,
    place               VARCHAR(255),
    minimum_capacity    INTEGER      NOT NULL,
    maximum_capacity    INTEGER      NOT NULL,
    created_generation  INTEGER      NOT NULL,
    image_urls          TEXT         NOT NULL,
    created_at          TIMESTAMP    NOT NULL,
    updated_at          TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_flash_meeting UNIQUE (meeting_id),
    CONSTRAINT fk_flash_leader_user
        FOREIGN KEY (leader_user_id) REFERENCES users (id),
    CONSTRAINT fk_flash_meeting
        FOREIGN KEY (meeting_id) REFERENCES meeting (id)
);

CREATE TABLE subway_station
(
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    name       VARCHAR(255) NOT NULL,
    lines      TEXT         NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_subway_station_name UNIQUE (name)
);

CREATE TABLE sopt_map
(
    id                 BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    nearby_station_ids TEXT         NOT NULL,
    place_name         VARCHAR(255) NOT NULL,
    description        VARCHAR(500),
    map_tags           TEXT         NOT NULL,
    naver_link         VARCHAR(255),
    kakao_link         VARCHAR(500),
    good_point VARCHAR(80),
    bad_point VARCHAR(80),
    capacity INTEGER,
    total_price BIGINT,
    nights INTEGER,
    reservation_link VARCHAR(1000),
    road_address VARCHAR(255),
    detail_address VARCHAR(100),
    kakao_place_name VARCHAR(100),
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),

    creator_id         BIGINT       NOT NULL,
    created_at         TIMESTAMP    NOT NULL,
    updated_at         TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sopt_map_place_name UNIQUE (place_name),
    CONSTRAINT fk_sopt_map_creator
        FOREIGN KEY (creator_id) REFERENCES users (id)
);

CREATE TABLE map_recommended
(
    id          BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id     BIGINT    NOT NULL,
    sopt_map_id BIGINT    NOT NULL,
    active      BOOLEAN   NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_map_recommended_user_map
        UNIQUE (user_id, sopt_map_id),
    CONSTRAINT fk_map_recommended_user
        FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_map_recommended_map
        FOREIGN KEY (sopt_map_id)
        REFERENCES sopt_map (id) ON DELETE CASCADE
);

CREATE TABLE event_gift
(
    id         BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id    BIGINT,
    map_id     BIGINT,
    gift_url   VARCHAR(255) NOT NULL,
    claimable  BOOLEAN      NOT NULL,
    active     BOOLEAN      NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_event_gift_user
        FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_event_gift_map
        FOREIGN KEY (map_id)
        REFERENCES sopt_map (id) ON DELETE SET NULL
);

CREATE TABLE meeting_demand_wait
(
    id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_id BIGINT    NOT NULL,
    user_id           BIGINT    NOT NULL,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_demand_wait_demand_user
        UNIQUE (meeting_demand_id, user_id),
    CONSTRAINT fk_meeting_demand_wait_demand
        FOREIGN KEY (meeting_demand_id)
        REFERENCES meeting_demand (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_demand_wait_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_demand_wait_history
(
    id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_id BIGINT    NOT NULL,
    user_id           BIGINT    NOT NULL,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_demand_wait_history_demand_user
        UNIQUE (meeting_demand_id, user_id),
    CONSTRAINT fk_meeting_demand_wait_history_demand
        FOREIGN KEY (meeting_demand_id)
        REFERENCES meeting_demand (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_demand_wait_history_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_demand_comment
(
    id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_id BIGINT    NOT NULL,
    user_id           BIGINT,
    contents          TEXT      NOT NULL,
    depth             INTEGER   NOT NULL,
    comment_order     INTEGER   NOT NULL,
    parent_id         BIGINT,
    like_count        INTEGER   NOT NULL,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_demand_comment_demand
        FOREIGN KEY (meeting_demand_id)
        REFERENCES meeting_demand (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_demand_comment_user
        FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_meeting_demand_comment_parent
        FOREIGN KEY (parent_id)
        REFERENCES meeting_demand_comment (id) ON DELETE CASCADE
);

CREATE TABLE meeting_demand_comment_profile
(
    id                     BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_id      BIGINT      NOT NULL,
    user_id                BIGINT      NOT NULL,
    anonymous_nickname     VARCHAR(30) NOT NULL,
    anonymous_image_number INTEGER     NOT NULL,
    created_at             TIMESTAMP   NOT NULL,
    updated_at             TIMESTAMP   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_demand_comment_profile_demand_user
        UNIQUE (meeting_demand_id, user_id),
    CONSTRAINT fk_meeting_demand_comment_profile_demand
        FOREIGN KEY (meeting_demand_id)
        REFERENCES meeting_demand (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_demand_comment_profile_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_demand_report
(
    id          BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id     BIGINT      NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id   BIGINT      NOT NULL,
    created_at  TIMESTAMP   NOT NULL,
    updated_at  TIMESTAMP   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_demand_report_user_target
        UNIQUE (user_id, target_type, target_id),
    CONSTRAINT fk_meeting_demand_report_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_demand_comment_like
(
    id                        BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_demand_comment_id BIGINT    NOT NULL,
    user_id                   BIGINT    NOT NULL,
    created_at                TIMESTAMP NOT NULL,
    updated_at                TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_meeting_demand_comment_like_comment_user
        UNIQUE (meeting_demand_comment_id, user_id),
    CONSTRAINT fk_meeting_demand_comment_like_comment
        FOREIGN KEY (meeting_demand_comment_id)
        REFERENCES meeting_demand_comment (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_demand_comment_like_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE meeting_demand_opened_notification
(
    id         BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    meeting_id BIGINT    NOT NULL,
    sent_at    TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_meeting_demand_opened_notification_meeting_id
        UNIQUE (meeting_id)
);

CREATE TABLE mumu_text
(
    id              BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    text            TEXT         NOT NULL,
    category        VARCHAR(255) NOT NULL,
    show_start_date TIMESTAMP    NOT NULL,
    show_end_date   TIMESTAMP    NOT NULL,
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE mumu_post_write_history
(
    id           BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id      BIGINT    NOT NULL,
    written_date DATE      NOT NULL,
    created_at   TIMESTAMP NOT NULL,
    updated_at   TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mumu_post_write_history_user_date
        UNIQUE (user_id, written_date),
    CONSTRAINT fk_mumu_post_write_history_user
        FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE tag
(
    id                    BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    tag_type              VARCHAR(20) NOT NULL,
    meeting_id            BIGINT      NOT NULL,
    flash_id              BIGINT,
    welcome_message_types TEXT        NOT NULL,
    meeting_keyword_types TEXT        NOT NULL,
    created_at            TIMESTAMP   NOT NULL,
    updated_at            TIMESTAMP   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_tag_meeting UNIQUE (meeting_id),
    CONSTRAINT uk_tag_flash UNIQUE (flash_id),
    CONSTRAINT fk_tag_meeting
        FOREIGN KEY (meeting_id) REFERENCES meeting (id),
    CONSTRAINT fk_tag_flash
        FOREIGN KEY (flash_id) REFERENCES flash (id)
);

-- ============================================================
-- Crew 모임 게시판(무무) — domain-playground/post/*
-- 레거시 Playground 커뮤니티(community_post 등)와 물리적으로 분리된 별도 테이블. 두 기능을 하나의 테이블로
-- 병합하면 레거시 Playground 원본 컬럼(anonymous_profile_id, sopticle_url, is_question 등)이 유실되고
-- 커뮤니티 71개 API 계약이 깨지므로, 저장 모델은 분리하고 필요 시 Port 계층에서만 통합 창구를 둔다.
-- meeting_id는 통합 Crew의 meeting을 가리키지만,
-- 현재 DEV 스키마와 동일하게 meeting_post에는 별도 FK를 두지 않는다.
-- ============================================================

CREATE TABLE meeting_post
(
    id              BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    writer_id       BIGINT,
    category        VARCHAR(20)  NOT NULL,
    content_type    VARCHAR(20)  NOT NULL,
    meeting_id      BIGINT       NOT NULL,
    title           VARCHAR(255),
    content         TEXT         NOT NULL,
    images          TEXT[],
    hits            INT          NOT NULL DEFAULT 0,
    comment_count   INT          NOT NULL DEFAULT 0,
    like_count      INT          NOT NULL DEFAULT 0,
    is_question     BOOLEAN      NOT NULL DEFAULT FALSE,
    is_blind_writer BOOLEAN      NOT NULL DEFAULT FALSE,
    is_reported     BOOLEAN      NOT NULL DEFAULT FALSE,
    is_hot          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_post_writer FOREIGN KEY (writer_id) REFERENCES users (id)
);

CREATE TABLE meeting_post_comment
(
    id                BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    post_id           BIGINT    NOT NULL,
    writer_id         BIGINT,
    content           TEXT      NOT NULL,
    parent_comment_id BIGINT,
    depth             INT       NOT NULL DEFAULT 0,
    comment_order     INT       NOT NULL DEFAULT 0,
    like_count        INT       NOT NULL DEFAULT 0,
    is_deleted        BOOLEAN   NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_post_comment_post FOREIGN KEY (post_id) REFERENCES meeting_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_post_comment_writer FOREIGN KEY (writer_id) REFERENCES users (id)
);

CREATE TABLE meeting_post_like
(
    meeting_post_like_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    post_id              BIGINT    NOT NULL,
    user_id              BIGINT    NOT NULL,
    created_at            TIMESTAMP NOT NULL,
    updated_at            TIMESTAMP NOT NULL,
    PRIMARY KEY (meeting_post_like_id),
    CONSTRAINT fk_meeting_post_like_post FOREIGN KEY (post_id) REFERENCES meeting_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_post_like_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_meeting_post_like_post_user UNIQUE (post_id, user_id)
);

CREATE TABLE meeting_post_comment_like
(
    meeting_post_comment_like_id BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    comment_id                   BIGINT    NOT NULL,
    user_id                      BIGINT    NOT NULL,
    created_at                   TIMESTAMP NOT NULL,
    updated_at                   TIMESTAMP NOT NULL,
    PRIMARY KEY (meeting_post_comment_like_id),
    CONSTRAINT fk_meeting_post_comment_like_comment FOREIGN KEY (comment_id) REFERENCES meeting_post_comment (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_post_comment_like_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_meeting_post_comment_like_comment_user UNIQUE (comment_id, user_id)
);

CREATE TABLE meeting_post_report
(
    id          BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    post_id     BIGINT    NOT NULL,
    reporter_id BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_post_report_post FOREIGN KEY (post_id) REFERENCES meeting_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_post_report_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT uk_meeting_post_report_post_reporter UNIQUE (post_id, reporter_id)
);

CREATE TABLE meeting_post_comment_report
(
    id          BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    comment_id  BIGINT    NOT NULL,
    reporter_id BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_meeting_post_comment_report_comment FOREIGN KEY (comment_id) REFERENCES meeting_post_comment (id) ON DELETE CASCADE,
    CONSTRAINT fk_meeting_post_comment_report_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT uk_meeting_post_comment_report_comment_reporter UNIQUE (comment_id, reporter_id)
);

-- ============================================================
-- Playground 프로젝트 도메인
-- ============================================================

CREATE TABLE projects
(
    id              BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    creator_id      BIGINT,
    name            VARCHAR(255),
    generation      INTEGER,
    category        VARCHAR(255),
    start_at        DATE,
    end_at          DATE,
    service_type    TEXT[],
    is_available    BOOLEAN,
    is_founding     BOOLEAN,
    summary         TEXT,
    detail          TEXT,
    logo_image      VARCHAR(255),
    thumbnail_image VARCHAR(255),
    images          TEXT[],
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE links
(
    id         BIGINT NOT NULL GENERATED ALWAYS AS IDENTITY,
    project_id BIGINT,
    title      VARCHAR(255),
    url        VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_links_project FOREIGN KEY (project_id) REFERENCES projects (id)
);

CREATE TABLE project_users
(
    id             BIGINT  NOT NULL GENERATED ALWAYS AS IDENTITY,
    project_id     BIGINT,
    user_id        BIGINT,
    role           VARCHAR(255),
    description    TEXT,
    is_team_member BOOLEAN,
    PRIMARY KEY (id),
    CONSTRAINT fk_project_users_project FOREIGN KEY (project_id) REFERENCES projects (id)
);

CREATE TABLE coffee_chat_review
(
    id                      BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    reviewer_id             BIGINT      NOT NULL,
    coffee_chat_id          BIGINT      NOT NULL,
    anonymous_profile_image BIGINT      NOT NULL,
    nickname                VARCHAR(10) NOT NULL,
    content                 TEXT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_coffee_chat_review_image FOREIGN KEY (anonymous_profile_image) REFERENCES anonymous_profile_image (id)
);

-- ============================================================
-- Playground 기타 도메인
-- ============================================================

CREATE TABLE popup
(
    id                             BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    start_date                     DATE         NOT NULL,
    end_date                       DATE         NOT NULL,
    pc_image_url                   VARCHAR(255) NOT NULL,
    mobile_image_url               VARCHAR(255) NOT NULL,
    link_url                       VARCHAR(255),
    open_in_new_tab                BOOLEAN,
    show_only_to_recent_generation BOOLEAN,
    created_at                     TIMESTAMP    NOT NULL,
    updated_at                     TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE user_resolution
(
    id              BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id         BIGINT    NOT NULL,
    content         TEXT      NOT NULL,
    generation      INTEGER   NOT NULL,
    resolution_tags VARCHAR(255),
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE user_resolution_lucky_pick
(
    id         BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    user_id    BIGINT    NOT NULL,
    result     BOOLEAN   NOT NULL DEFAULT FALSE,
    has_drawn  BOOLEAN   NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_user_resolution_lucky_pick_user UNIQUE (user_id)
);

-- 회식 1차 스프린트 (#118). 통합 스키마의 BIGINT ID 및 snake_case 규칙을 따른다.
CREATE TABLE dining_round
(
    id BIGINT NOT NULL GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    meeting_id BIGINT NOT NULL,
    place VARCHAR(30),
    naver_map_link VARCHAR(500),
    kakao_map_link VARCHAR(500),
    start_time TIME,
    status VARCHAR(255) NOT NULL DEFAULT 'OPEN',
    closed_at TIMESTAMP,
    is_place_modified BOOLEAN NOT NULL DEFAULT FALSE,
    is_link_modified BOOLEAN NOT NULL DEFAULT FALSE,
    is_start_time_modified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dining_round_meeting FOREIGN KEY (meeting_id) REFERENCES meeting (id) ON DELETE CASCADE
);
CREATE INDEX dining_round_meeting_index ON dining_round (meeting_id);
CREATE INDEX dining_round_open_index ON dining_round (status) WHERE status = 'OPEN';

CREATE TABLE dining_attendance
(
    id BIGINT NOT NULL GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    payer_status VARCHAR(255),
    payer_requested_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dining_attendance_round FOREIGN KEY (round_id) REFERENCES dining_round (id) ON DELETE CASCADE,
    CONSTRAINT fk_dining_attendance_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_dining_attendance_round_user UNIQUE (round_id, user_id)
);
CREATE INDEX dining_attendance_user_index ON dining_attendance (user_id);
CREATE INDEX dining_attendance_round_created_index ON dining_attendance (round_id, created_at, id);

-- 삭제 후에도 스냅샷을 유지하므로 원본 데이터에 대한 FK는 두지 않는다.
CREATE TABLE dining_deletion_history
(
    id BIGINT NOT NULL GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    meeting_id BIGINT NOT NULL,
    target_type VARCHAR(255) NOT NULL,
    target_id BIGINT NOT NULL,
    deleted_by_user_id BIGINT NOT NULL,
    snapshot JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX dining_deletion_history_meeting_index ON dining_deletion_history (meeting_id);

-- 솝모담 (#150). 애플리케이션이 uk_sopmodam_* 제약 이름으로 중복 투표·답변을 판별하므로 이름을 바꾸지 않는다.
CREATE TABLE sopmodam_round
(
    id                   BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    generation           INTEGER      NOT NULL,
    event_name           VARCHAR(255) NOT NULL,
    vote_start_at        TIMESTAMP    NOT NULL,
    vote_end_at          TIMESTAMP    NOT NULL,
    selected_question_id BIGINT,
    answer_end_at        TIMESTAMP    NOT NULL,
    created_at           TIMESTAMP    NOT NULL,
    updated_at           TIMESTAMP    NOT NULL,
    PRIMARY KEY (id)
);
CREATE INDEX idx_sopmodam_round_vote_start_at ON sopmodam_round (vote_start_at);

CREATE TABLE sopmodam_question
(
    id          BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    round_id    BIGINT       NOT NULL,
    content     VARCHAR(255) NOT NULL,
    is_selected BOOLEAN      NOT NULL DEFAULT FALSE,
    vote_count  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sopmodam_question_round FOREIGN KEY (round_id) REFERENCES sopmodam_round (id)
);
CREATE INDEX idx_sopmodam_question_round_id ON sopmodam_question (round_id);

-- 회차당 1인 1표를 유니크 제약으로 보장하기 위해 round_id 를 함께 저장한다.
CREATE TABLE sopmodam_question_vote
(
    id          BIGINT    NOT NULL GENERATED ALWAYS AS IDENTITY,
    round_id    BIGINT    NOT NULL,
    question_id BIGINT    NOT NULL,
    member_id   BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sopmodam_question_vote_round FOREIGN KEY (round_id) REFERENCES sopmodam_round (id),
    CONSTRAINT fk_sopmodam_question_vote_question FOREIGN KEY (question_id) REFERENCES sopmodam_question (id),
    CONSTRAINT fk_sopmodam_question_vote_member FOREIGN KEY (member_id) REFERENCES users (id),
    CONSTRAINT uk_sopmodam_question_vote_round_member UNIQUE (round_id, member_id)
);

CREATE TABLE sopmodam_answer
(
    id          BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    question_id BIGINT       NOT NULL,
    member_id   BIGINT       NOT NULL,
    content     VARCHAR(500) NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sopmodam_answer_question FOREIGN KEY (question_id) REFERENCES sopmodam_question (id),
    CONSTRAINT fk_sopmodam_answer_member FOREIGN KEY (member_id) REFERENCES users (id),
    CONSTRAINT uk_sopmodam_answer_question_member UNIQUE (question_id, member_id)
);

-- ============================================================
-- coffee_chat.career 값 마이그레이션
-- JUNIOR / MIDDLE / SENIOR → EMPLOYEE (직장 경험으로 통합)
-- ============================================================
UPDATE coffee_chat
SET career = 'EMPLOYEE'
WHERE career IN ('JUNIOR', 'MIDDLE', 'SENIOR');
