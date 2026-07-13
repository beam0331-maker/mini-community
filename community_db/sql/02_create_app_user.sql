-- 커뮤니티 프로젝트 DB 설계 가이드 v1.0 6장 / 개발 가이드 9.6
-- 애플리케이션은 root가 아닌, community 스키마 하나에만 권한이 있는 전용 계정을 사용한다(전역 권한 없음 = 최소 권한).
-- ddl-auto=update가 기동 시 테이블/컬럼/인덱스를 직접 생성·변경하므로 CRUD 권한만으로는 부족해 스키마 범위 ALL PRIVILEGES를 부여한다.
-- <강력한_비밀번호로_교체> 부분을 실제 비밀번호로 바꾼 뒤 실행할 것 (이 값은 k8s Secret의 DB_PASSWORD와 동일해야 함).

CREATE USER IF NOT EXISTS 'community_app'@'%' IDENTIFIED BY '<강력한_비밀번호로_교체>';

GRANT ALL PRIVILEGES ON community.* TO 'community_app'@'%';

FLUSH PRIVILEGES;
