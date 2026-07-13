-- 커뮤니티 프로젝트 DB 설계 가이드 v1.0 2장 기준 스키마.
-- 실제 테이블은 community_was 기동 시 Hibernate(ddl-auto=update)가 엔티티 매핑을 보고 자동 생성하므로
-- 이 스크립트를 반드시 수동 실행할 필요는 없다. 다만 DB 설계 가이드 3장이 예고한 대로 Flyway/Liquibase
-- 마이그레이션으로 전환할 때 V1__init.sql로 그대로 옮길 수 있도록, Hibernate가 생성할 스키마를 문서화해 둔다.

USE community;

-- 2.1 users
CREATE TABLE IF NOT EXISTS users (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    username                VARCHAR(50)  NOT NULL,
    password                VARCHAR(255) NOT NULL,
    email                   VARCHAR(100) NOT NULL,
    nickname                VARCHAR(50)  NOT NULL,
    created_at              DATETIME     NOT NULL,
    failed_login_attempts   INT          NOT NULL DEFAULT 0,
    account_locked_until    DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.2 posts
CREATE TABLE IF NOT EXISTS posts (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    content     LONGTEXT     NOT NULL,
    created_at  DATETIME     NOT NULL,
    updated_at  DATETIME     NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_posts_user_id FOREIGN KEY (user_id) REFERENCES users (id),
    KEY idx_posts_created_at (created_at),
    KEY idx_posts_user_id_created_at (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.3 idempotency_keys
CREATE TABLE IF NOT EXISTS idempotency_keys (
    idempotency_key  VARCHAR(36)  NOT NULL,
    request_hash     VARCHAR(64)  NOT NULL,
    response_status  INT          NOT NULL,
    response_body    LONGTEXT     NOT NULL,
    created_at       DATETIME     NOT NULL,
    PRIMARY KEY (idempotency_key),
    KEY idx_idempotency_keys_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
