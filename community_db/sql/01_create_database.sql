-- 커뮤니티 프로젝트 DB 설계 가이드 v1.0 5장 - 한글(닉네임/게시글)과 이모지까지 지원하기 위해 utf8mb4 사용
CREATE DATABASE IF NOT EXISTS community
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
