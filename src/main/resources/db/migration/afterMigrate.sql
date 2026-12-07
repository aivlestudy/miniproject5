-- 마이그레이션 잠금이 풀린 뒤 실행됨 (V1 안에서는 Flyway가 이 테이블을 잠가 실패). 매 실행마다 돌아도 무해
ALTER TABLE flyway_schema_history ENABLE ROW LEVEL SECURITY;
