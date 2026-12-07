-- RE:VIEW 초기 스키마 (ERD.md 9장 기준)

CREATE TYPE reading_status AS ENUM ('WANT_TO_READ', 'READING', 'COMPLETED');
CREATE TYPE ai_image_status AS ENUM ('NOT_GENERATED', 'GENERATING', 'COMPLETED', 'FAILED');

CREATE TABLE member (
    member_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL
);

-- 공통 도서: 최초 등록 후 수정·삭제 없음
CREATE TABLE books (
    book_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    isbn       VARCHAR(13) UNIQUE CHECK (isbn ~ '^97[89][0-9]{10}$'),
    title      VARCHAR(200) NOT NULL,
    author     VARCHAR(200) NOT NULL,
    category   VARCHAR(100) NOT NULL CHECK (category IN ('소설', '에세이', 'IT', '과학', '기타')),
    created_at TIMESTAMP    NOT NULL
);

CREATE TABLE user_book (
    user_book_id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id          BIGINT          NOT NULL REFERENCES member (member_id) ON DELETE CASCADE,
    book_id            BIGINT          NOT NULL REFERENCES books (book_id) ON DELETE RESTRICT,
    reading_status     reading_status  NOT NULL DEFAULT 'WANT_TO_READ',
    started_at         DATE,
    completed_at       DATE,
    cover_image_url    TEXT,
    cover_image_status ai_image_status NOT NULL DEFAULT 'NOT_GENERATED',
    created_at         TIMESTAMP       NOT NULL,
    updated_at         TIMESTAMP       NOT NULL,
    UNIQUE (member_id, book_id),
    CHECK (completed_at >= started_at)
);

CREATE TABLE book_review (
    review_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_book_id BIGINT    NOT NULL UNIQUE REFERENCES user_book (user_book_id) ON DELETE CASCADE,
    rating       SMALLINT  NOT NULL CHECK (rating BETWEEN 1 AND 5),
    content      TEXT      NOT NULL,
    created_at   TIMESTAMP NOT NULL,
    updated_at   TIMESTAMP NOT NULL
);

CREATE TABLE book_calendar (
    calendar_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_book_id    BIGINT          NOT NULL REFERENCES user_book (user_book_id) ON DELETE CASCADE,
    reading_date    DATE            NOT NULL,
    pages_read      INT             NOT NULL CHECK (pages_read >= 1),
    reading_minutes INT             NOT NULL DEFAULT 0 CHECK (reading_minutes BETWEEN 0 AND 1440),
    memo            TEXT,
    ai_image_url    TEXT,
    ai_image_status ai_image_status NOT NULL DEFAULT 'NOT_GENERATED',
    created_at      TIMESTAMP       NOT NULL,
    updated_at      TIMESTAMP       NOT NULL
);

CREATE INDEX idx_book_calendar_user_book_date ON book_calendar (user_book_id, reading_date);

-- Supabase Data API(anon 키)로 public 테이블에 접근하지 못하게 막음. 앱은 테이블 소유자(postgres)로 접속해 영향 없음
ALTER TABLE member ENABLE ROW LEVEL SECURITY;
ALTER TABLE books ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_book ENABLE ROW LEVEL SECURITY;
ALTER TABLE book_review ENABLE ROW LEVEL SECURITY;
ALTER TABLE book_calendar ENABLE ROW LEVEL SECURITY;
