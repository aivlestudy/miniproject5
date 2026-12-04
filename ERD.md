# 독서 기록 서비스 API 명세서
## 1. 개요

최종안은 프론트엔드 [aivlestudy/miniproject4](https://github.com/aivlestudy/miniproject4)(React 19 + MUI)의 화면과 호출 방식에 맞춘 22개 엔드포인트입니다. 회원가입·로그인·토큰 재발급을 뺀 모든 요청에 JWT가 필요합니다.

| 항목                       | 내용                                                                               |
| ------------------------ | -------------------------------------------------------------------------------- |
| Base URL                 | `/api/v1` — Vite 개발 서버가 `/api`를 백엔드(예: `http://localhost:8080`)로 프록시해 CORS 없이 호출 |
| Content-Type             | `application/json` (요청·응답 모두)                                                    |
| 인증 헤더                    | `Authorization: Bearer {accessToken}`                                            |
| date                     | `YYYY-MM-DD`                                                                     |
| timestamp                | ISO 8601 UTC, 프론트 `toISOString()`과 같은 형식 (예: `2026-12-04T06:17:00.000Z`)         |
| `createdAt`, `updatedAt` | 서버가 채움. 요청에 넣어도 무시 (지금 프론트는 직접 보내고 있음)                                           |
| 필드 이름                    | JSON은 camelCase, DB는 snake\_case                                                 |

### 1.1 응답 형식

성공 응답은 감싸지 않고 리소스 자체를 돌려줍니다. 지금 프론트의 `request()`가 `response.json()`을 그대로 쓰는 방식과 같습니다.

| 요청 | 성공 응답 |
| --- | --- |
| 조회 | `200` 리소스 또는 배열 |
| 생성 | `201` 생성된 리소스 전체 (프론트가 그대로 목록에 넣음) |
| 수정 | `200` 수정된 리소스 전체 (프론트가 목록의 항목을 교체) |
| 삭제 | `200` `{}` — json-server와 같음. `request()`가 본문을 JSON으로 읽어서 204는 쓰지 않음 |

실패 응답은 아래 형식이며, 화면에는 `message`를 그대로 보여 줍니다. `fields`는 400일 때만 있습니다.

```json
{
  "status": 400,
  "code": "INVALID_INPUT",
  "message": "내용을 10자 이상 입력하세요.",
  "fields": [{ "field": "content", "reason": "공백 제외 10~1000자" }]
}
```

### 1.2 Enum

| 이름 | 값 | 프론트 기준 |
| --- | --- | --- |
| `Category` | `소설`, `에세이`, `IT`, `과학`, `기타` | `utils/categories.js` |
| `SortType` | `newest`(기본), `oldest`, `rating`, `title` | `BookList` 정렬 메뉴 |
| `ImageQuality` | `low`, `medium`(기본), `high` | `BookDetail` 표지 품질 |
| `ReadingStatus` | `WANT_TO_READ`(기본, 읽고 싶은 책), `READING`(읽는 중), `COMPLETED`(완독) | 새로 추가 |
| `AiImageStatus` | `NOT_GENERATED`(기본), `GENERATING`, `COMPLETED`, `FAILED` | 새로 추가 |

### 1.3 입력 규칙

`BookForm`의 검사 규칙을 서버에서도 똑같이 검사합니다. 지금은 화면에서만 검사하고 json-server는 받은 값을 그대로 저장합니다.

| 필드 | 규칙 | 저장 위치 |
| --- | --- | --- |
| `title` | 공백 제외 1\~50자 | `BOOK.title` |
| `author` | 공백 제외 1\~200자 | `BOOK.author` |
| `category` | `Category` 중 하나 | `BOOK.category` |
| `isbn` | 선택, 최대 20자 | `BOOK.isbn` |
| `rating` | 정수 1\~5 | `BOOK_REVIEW.rating` |
| `content` | 공백 제외 10\~1,000자 | `BOOK_REVIEW.content` |

### 1.4 에러 코드

| HTTP | code                                                                                 | 상황                               |
| ---- | ------------------------------------------------------------------------------------ | -------------------------------- |
| 400  | `INVALID_INPUT`                                                                      | 필수값 누락, 형식·범위 오류                 |
| 400  | `AI_SAFETY_REJECTED`                                                                 | OpenAI 안전 필터에 걸림                 |
| 401  | `UNAUTHORIZED`                                                                       | 토큰 없음, 만료, 위조                    |
| 401  | `INVALID_CREDENTIALS`                                                                | 이메일 또는 비밀번호 불일치                  |
| 403  | `FORBIDDEN`                                                                          | 다른 회원의 서재·기록에 접근                 |
| 404  | `BOOK_NOT_FOUND` / `USER_BOOK_NOT_FOUND` / `CALENDAR_NOT_FOUND` / `REVIEW_NOT_FOUND` | 대상 없음                            |
| 409  | `DUPLICATE_EMAIL`                                                                    | 이미 가입된 이메일                       |
| 409  | `DUPLICATE_USER_BOOK`                                                                | 이미 서재에 있는 책                      |
| 409  | `BOOK_SHARED`                                                                        | 다른 회원도 담은 책의 제목·저자·카테고리 수정       |
| 409  | `AI_IMAGE_IN_PROGRESS`                                                               | 이미 이미지를 만드는 중                    |
| 422  | `INVALID_STATUS_TRANSITION`                                                          | 독서 기록이 있는 책을 `WANT_TO_READ`로 되돌림 |
| 429  | `AI_RATE_LIMITED`                                                                    | OpenAI 사용 한도 초과                  |
| 500  | `INTERNAL_ERROR`                                                                     | 서버 오류                            |
| 502  | `AI_GENERATION_FAILED`                                                               | OpenAI 오류, 응답에 이미지 없음, 180초 초과   |
| 503  | `AI_NOT_CONFIGURED`                                                                  | 서버에 OpenAI API 키가 없음             |

서재·기록·리뷰는 `USER_BOOK.member_id`가 토큰의 회원과 같은지 확인하고, 다르면 403을 돌려줍니다.

## 2. 프론트엔드 연동 (miniproject4 기준)

지금 프론트의 "도서" 한 건은 최종안의 서재 항목(`USER_BOOK` + `BOOK` + `BOOK_REVIEW`) 한 건과 같습니다. 그래서 서재 API가 지금 `books`와 같은 평면 구조로 응답하고, 목록 필터·정렬·카테고리 권수 계산 코드는 그대로 쓸 수 있습니다.

| 화면·기능               | 지금 호출                                              | 최종 API                                               | 바뀌는 점                                             |
| ------------------- | -------------------------------------------------- | ---------------------------------------------------- | ------------------------------------------------- |
| 서가 목록, 검색, 카테고리, 정렬 | `GET :3000/books`                                  | `GET /user-books`                                    | 응답 필드 같음, `id` → `userBookId`                     |
| 상세                  | `GET :3000/books/:id`                              | `GET /user-books/{userBookId}`                       | 독서 통계 필드 추가                                       |
| 새 책 꽂기              | `POST :3000/books`                                 | `POST /user-books`                                   | `coverImageUrl`, `createdAt`, `updatedAt`은 보내지 않음 |
| 책 정보 고치기            | `PATCH :3000/books/:id`                            | `PATCH /user-books/{userBookId}`                     | 바뀐 필드만 보내는 방식 그대로, `updatedAt`은 빼기                |
| 삭제                  | `DELETE :3000/books/:id`                           | `DELETE /user-books/{userBookId}`                    | 응답 `200 {}` 그대로                                   |
| AI 표지               | `POST /api/generate-cover` 후 `PATCH coverImageUrl` | `POST /user-books/{userBookId}/cover`                | 2번 호출 → 1번. 서버가 만들고 저장한 뒤 URL을 돌려줌                |
| 로그인                 | 없음                                                 | `/auth/*`, `/members/me`                             | 새 화면                                              |
| 독서 캘린더              | 없음                                                 | `/user-books/{userBookId}/calendars`, `/calendars/*` | 새 화면                                              |

프론트에서 고칠 곳:

1. `vite.config.js` — `server.proxy`에 `'/api': 'http://localhost:8080'`을 넣고, `local-ai-cover` 미들웨어와 `.env`의 `OPEN_API_KEY`는 백엔드로 옮깁니다.
2. `App.jsx` — `API` 상수를 `/api/v1/user-books`로 바꾸고, `request()`에 `Authorization` 헤더를 붙이고, 실패 시 응답 본문의 `message`를 알림에 씁니다.
3. `book.id`를 쓰는 곳(`App.jsx`, `BookItem.jsx`)을 `book.userBookId`로 바꿉니다.
4. `handleSave` — `POST`에서 `coverImageUrl`, `createdAt`, `updatedAt`을, `PATCH`에서 `updatedAt`을 뺍니다.
5. `handleGenerateCover` — 1\~4단계를 `POST /user-books/{id}/cover` 한 번으로 줄이고, 응답의 `coverImageUrl`로 화면을 갱신합니다.
6. 새로 만들 화면 — 로그인·회원가입, 폼의 독서 상태 선택, 독서 캘린더.

표지는 이제 base64 Data URL이 아니라 파일 저장소 URL로 저장하므로, README에 적힌 `db.json` 크기 문제도 사라집니다.

## 3. API 목록

22개 엔드포인트 중 1\~3번만 인증 없이 호출합니다. 경로는 모두 `/api/v1` 기준입니다.

| No | 도메인 | Method | URI | 설명 | 인증 | 관련 테이블 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 인증 | POST | `/auth/signup` | 회원가입 | X | MEMBER |
| 2 | 인증 | POST | `/auth/login` | 로그인, 토큰 발급 | X | MEMBER |
| 3 | 인증 | POST | `/auth/reissue` | Access Token 재발급 | X | - |
| 4 | 회원 | GET | `/members/me` | 내 정보 | O | MEMBER, USER\_BOOK |
| 5 | 회원 | DELETE | `/members/me` | 회원 탈퇴 | O | 전체 |
| 6 | 도서 | GET | `/books` | 도서 검색 (기존 책 찾아 꽂기) | O | BOOK |
| 7 | 도서 | GET | `/books/{bookId}` | 도서 상세 | O | BOOK |
| 8 | 내 서재 | POST | `/user-books` | 책 꽂기 (도서·리뷰 함께 저장) | O | USER\_BOOK, BOOK, BOOK\_REVIEW |
| 9 | 내 서재 | GET | `/user-books` | 서가 목록 | O | USER\_BOOK, BOOK, BOOK\_REVIEW |
| 10 | 내 서재 | GET | `/user-books/{userBookId}` | 책 상세 | O | USER\_BOOK, BOOK, BOOK\_REVIEW, BOOK\_CALENDAR |
| 11 | 내 서재 | PATCH | `/user-books/{userBookId}` | 책 정보·독서 상태·리뷰 수정 | O | USER\_BOOK, BOOK, BOOK\_REVIEW |
| 12 | 내 서재 | DELETE | `/user-books/{userBookId}` | 서재에서 책 삭제 | O | USER\_BOOK 하위 전체 |
| 13 | 내 서재 | DELETE | `/user-books/{userBookId}/review` | 리뷰만 삭제 | O | BOOK\_REVIEW |
| 14 | 내 서재 | POST | `/user-books/{userBookId}/cover` | AI 표지 생성 | O | BOOK\_REVIEW |
| 15 | 독서 캘린더 | POST | `/user-books/{userBookId}/calendars` | 독서 기록 작성 | O | BOOK\_CALENDAR |
| 16 | 독서 캘린더 | GET | `/user-books/{userBookId}/calendars` | 책별 독서 기록 | O | BOOK\_CALENDAR |
| 17 | 독서 캘린더 | GET | `/calendars/monthly` | 월별 캘린더 | O | BOOK\_CALENDAR, USER\_BOOK, BOOK |
| 18 | 독서 캘린더 | GET | `/calendars/daily` | 하루 기록 | O | BOOK\_CALENDAR, USER\_BOOK, BOOK |
| 19 | 독서 캘린더 | GET | `/calendars/{calendarId}` | 기록 상세 | O | BOOK\_CALENDAR |
| 20 | 독서 캘린더 | PATCH | `/calendars/{calendarId}` | 기록 수정 | O | BOOK\_CALENDAR |
| 21 | 독서 캘린더 | DELETE | `/calendars/{calendarId}` | 기록 삭제 | O | BOOK\_CALENDAR |
| 22 | 독서 캘린더 | POST | `/calendars/{calendarId}/image` | AI 기록 이미지 생성 | O | BOOK\_CALENDAR |

리뷰는 프론트의 등록·수정 폼처럼 서재 API(8번, 11번)에서 함께 저장하므로 따로 만드는 API가 없습니다.

## 4. 인증·회원 API

로그인하면 Access Token(30분)과 Refresh Token(14일)을 받습니다. 프론트는 Access Token을 `request()`의 `Authorization` 헤더에 넣고, 401을 받으면 4.3으로 재발급한 뒤 한 번 다시 보냅니다.

### 4.1 회원가입 — `POST /auth/signup`

| 필드 | 타입 | 필수 | 규칙 |
| --- | --- | --- | --- |
| `email` | string | O | 이메일 형식, 최대 100자, 중복 불가 |
| `password` | string | O | 8\~20자, 영문·숫자 각 1자 이상 (BCrypt로 `password_hash`에 저장) |

```json
// Request
{ "email": "reader@example.com", "password": "bookLover123" }

// 201 Created
{ "memberId": 1, "email": "reader@example.com" }
```

에러: 400 `INVALID_INPUT`, 409 `DUPLICATE_EMAIL`

### 4.2 로그인 — `POST /auth/login`

```json
// Request
{ "email": "reader@example.com", "password": "bookLover123" }

// 200 OK
{
  "memberId": 1,
  "email": "reader@example.com",
  "tokenType": "Bearer",
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "accessTokenExpiresIn": 1800,
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

에러: 400 `INVALID_INPUT`, 401 `INVALID_CREDENTIALS` (이메일이 없을 때와 비밀번호가 틀렸을 때 같은 코드)

### 4.3 토큰 재발급 — `POST /auth/reissue`

```json
// Request
{ "refreshToken": "eyJhbGciOiJIUzI1NiJ9..." }

// 200 OK — Refresh Token도 새로 바꿔 줌
{
  "tokenType": "Bearer",
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "accessTokenExpiresIn": 1800,
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

에러: 401 `UNAUTHORIZED` (로그인 화면으로 이동)

### 4.4 내 정보 — `GET /members/me`

```json
// 200 OK
{
  "memberId": 1,
  "email": "reader@example.com",
  "readingSummary": { "wantToReadCount": 5, "readingCount": 2, "completedCount": 12 }
}
```

`readingSummary`는 `USER_BOOK.reading_status`별 개수입니다. 에러: 401 `UNAUTHORIZED`

### 4.5 회원 탈퇴 — `DELETE /members/me`

```json
// Request — 본인 확인용 비밀번호
{ "password": "bookLover123" }

// 200 OK
{}
```

회원의 `USER_BOOK`과 그 아래 `BOOK_REVIEW`, `BOOK_CALENDAR`, AI 이미지 파일을 함께 지웁니다. `BOOK`은 다른 회원도 쓰므로 남깁니다. 에러: 401 `UNAUTHORIZED`, 401 `INVALID_CREDENTIALS`

## 5. 도서 API

`BOOK`은 모든 회원이 함께 쓰는 도서 목록이며, 여기서는 조회만 합니다. 새 책은 6.1 책 꽂기에서 도서 정보를 함께 보내면 만들어집니다.

### 5.1 도서 검색 — `GET /books`

등록 폼에서 제목을 칠 때 기존 책을 찾아 `bookId`로 꽂기 위한 API입니다. 도서가 많아질 수 있어 이 API만 페이지를 나눕니다.

| Query | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `keyword` | string | X | 제목·저자 부분 일치 |
| `isbn` | string | X | ISBN 정확히 일치 |
| `category` | Category | X | 카테고리 일치 |
| `page` | number | X | 0부터, 기본 0 |
| `size` | number | X | 기본 20, 최대 100 |

```json
// GET /api/v1/books?keyword=데미안
// 200 OK
{
  "content": [
    { "bookId": 4, "isbn": null, "title": "데미안", "author": "헤르만 헤세", "category": "소설" }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false
}
```

### 5.2 도서 상세 — `GET /books/{bookId}`

```json
// 200 OK
{
  "bookId": 4,
  "isbn": null,
  "title": "데미안",
  "author": "헤르만 헤세",
  "category": "소설",
  "userBookId": 101,
  "createdAt": "2026-11-19T15:20:00.000Z",
  "updatedAt": "2026-11-19T15:20:00.000Z"
}
```

`userBookId`는 내 서재에 이 책이 있으면 그 ID, 없으면 `null`입니다. 에러: 404 `BOOK_NOT_FOUND`

## 6. 내 서재 API

서재 항목 하나가 프론트의 도서 한 권입니다. `BOOK`, `USER_BOOK`, `BOOK_REVIEW`를 합친 평면 구조(아래 `UserBook`)로 주고받고, 같은 책은 회원당 한 번만 꽂을 수 있습니다.

### 6.0 UserBook 필드

| 필드 | 타입 | 출처 | 프론트 기존 필드 |
| --- | --- | --- | --- |
| `userBookId` | number | `USER_BOOK.user_book_id` | `id` |
| `bookId` | number | `BOOK.book_id` | - |
| `isbn` | string \| null | `BOOK.isbn` | - |
| `title` | string | `BOOK.title` | `title` |
| `author` | string | `BOOK.author` | `author` |
| `category` | Category | `BOOK.category` | `category` |
| `readingStatus` | ReadingStatus | `USER_BOOK.reading_status` | 새 필드 |
| `startedAt` | date \| null | `USER_BOOK.started_at` | 새 필드 |
| `completedAt` | date \| null | `USER_BOOK.completed_at` | 새 필드 |
| `rating` | number \| null | `BOOK_REVIEW.rating` | `rating` |
| `content` | string \| null | `BOOK_REVIEW.content` | `content` |
| `coverImageUrl` | string \| null | `BOOK_REVIEW.ai_image_url` | `coverImageUrl` (`""` 대신 `null`) |
| `coverImageStatus` | AiImageStatus | `BOOK_REVIEW.ai_image_status` | 새 필드 |
| `createdAt` | timestamp | `USER_BOOK.created_at` (서재에 꽂은 시각) | `createdAt` |
| `updatedAt` | timestamp | `USER_BOOK.updated_at` (책·리뷰를 고칠 때도 갱신) | `updatedAt` |

리뷰가 없으면 `rating`, `content`, `coverImageUrl`은 `null`, `coverImageStatus`는 `NOT_GENERATED`입니다. `BookItem`·`BookCover`는 값이 없으면 별점과 표지를 숨기므로 그대로 동작하고, 검색에서만 `book.content ?? ''`로 바꿔야 합니다.

### 6.1 책 꽂기 — `POST /user-books`

기존 도서는 `bookId`로, 새 도서는 `title`·`author`·`category`로 보냅니다. 새 도서라도 같은 `isbn`의 `BOOK`이 있으면 그 책을 씁니다.

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `bookId` | number | 조건부 | 기존 도서를 꽂을 때 |
| `title`, `author`, `category` | string | 조건부 | `bookId`가 없을 때 모두 필수 |
| `isbn` | string | X | 새 도서의 ISBN |
| `rating`, `content` | number, string | X | 둘 다 보내면 리뷰를 함께 만듦 (하나만 보내면 400) |
| `readingStatus` | ReadingStatus | X | 기본값: 리뷰가 있으면 `COMPLETED`, 없으면 `WANT_TO_READ` |
| `startedAt`, `completedAt` | date | X | 비우면 6.4의 날짜 규칙대로 채움 |

지금 등록 폼(제목·저자·카테고리·별점·내용)을 그대로 보내면 완독한 책으로 꽂힙니다.

```json
// Request
{
  "title": "데미안",
  "author": "헤르만 헤세",
  "category": "소설",
  "rating": 4,
  "content": "소년 싱클레어가 신비로운 친구 데미안을 만나 밝은 세계와 어두운 세계 사이에서 방황하며 진정한 자기 자신을 찾아가는 성장 소설."
}

// 201 Created
{
  "userBookId": 101,
  "bookId": 4,
  "isbn": null,
  "title": "데미안",
  "author": "헤르만 헤세",
  "category": "소설",
  "readingStatus": "COMPLETED",
  "startedAt": "2026-12-04",
  "completedAt": "2026-12-04",
  "rating": 4,
  "content": "소년 싱클레어가 신비로운 친구 데미안을 만나 밝은 세계와 어두운 세계 사이에서 방황하며 진정한 자기 자신을 찾아가는 성장 소설.",
  "coverImageUrl": null,
  "coverImageStatus": "NOT_GENERATED",
  "createdAt": "2026-12-04T06:17:00.000Z",
  "updatedAt": "2026-12-04T06:17:00.000Z"
}
```

에러: 400 `INVALID_INPUT`, 404 `BOOK_NOT_FOUND`, 409 `DUPLICATE_USER_BOOK`

### 6.2 서가 목록 — `GET /user-books`

내 서재 전체를 `UserBook` 배열로 돌려줍니다. 서가는 모든 책과 카테고리별 권수를 한 번에 보여 주므로 페이지를 나누지 않습니다.

| Query | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `status` | ReadingStatus | X | 독서 상태 필터 |
| `category` | Category | X | 카테고리 필터 |
| `keyword` | string | X | 제목·저자·내용 부분 일치 (대소문자 무시) |
| `sort` | SortType | X | `newest` 등록일 내림차순, `oldest` 오름차순, `rating` 별점 높은순(없으면 끝), `title` 제목 가나다순 |

쿼리 없이 부르면 지금 `GET /books`와 같아서, 프론트의 화면 쪽 검색·필터·정렬 코드를 그대로 두어도 됩니다.

```json
// GET /api/v1/user-books
// 200 OK
[
  { "userBookId": 101, "bookId": 4, "title": "데미안", "...": "6.0의 모든 필드" }
]
```

### 6.3 책 상세 — `GET /user-books/{userBookId}`

`UserBook`에 독서 기록 통계 `stats`를 더해 돌려줍니다.

```json
// 200 OK
{
  "userBookId": 101,
  "...": "6.0의 모든 필드",
  "stats": {
    "recordCount": 3,
    "totalPagesRead": 84,
    "totalReadingMinutes": 150,
    "lastReadDate": "2026-12-03"
  }
}
```

에러: 403 `FORBIDDEN`, 404 `USER_BOOK_NOT_FOUND`

### 6.4 수정 — `PATCH /user-books/{userBookId}`

보낸 필드만 바꿉니다. 지금 `handleSave`처럼 바뀐 필드만 보내면 되고, 응답은 수정된 `UserBook` 전체입니다.

| 필드 | 바뀌는 곳 | 규칙 |
| --- | --- | --- |
| `title`, `author`, `category` | `BOOK` | 다른 회원도 이 책을 꽂았으면 409 `BOOK_SHARED` |
| `readingStatus`, `startedAt`, `completedAt` | `USER_BOOK` | 아래 날짜 규칙 |
| `rating`, `content` | `BOOK_REVIEW` | 리뷰가 없으면 둘 다 보내야 새로 만듦 |

```json
// Request — 별점만 고침
{ "rating": 5 }

// 200 OK — 수정된 UserBook 전체
```

독서 상태를 바꿀 때 서버가 날짜를 맞춥니다.

| 바꿀 상태 | `startedAt` | `completedAt` |
| --- | --- | --- |
| `WANT_TO_READ` | `null` | `null` |
| `READING` | 없으면 오늘 | `null` (재독 허용) |
| `COMPLETED` | 없으면 `completedAt`과 같은 날 | 없으면 오늘 |

에러: 400 `INVALID_INPUT` (`completedAt`이 `startedAt`보다 앞섬, 미래 날짜), 403 `FORBIDDEN`, 404 `USER_BOOK_NOT_FOUND`, 409 `BOOK_SHARED`, 422 `INVALID_STATUS_TRANSITION`

### 6.5 서재에서 삭제 — `DELETE /user-books/{userBookId}`

응답은 `200 {}`입니다. 이 책의 리뷰, 독서 기록, AI 이미지 파일도 함께 지웁니다. 에러: 403 `FORBIDDEN`, 404 `USER_BOOK_NOT_FOUND`

### 6.6 리뷰만 삭제 — `DELETE /user-books/{userBookId}/review`

응답은 `200 {}`이며, 이후 이 책의 `rating`, `content`, `coverImageUrl`은 `null`이 됩니다. 에러: 403 `FORBIDDEN`, 404 `REVIEW_NOT_FOUND`

### 6.7 AI 표지 생성 — `POST /user-books/{userBookId}/cover`

지금 `/api/generate-cover`가 하던 일을 백엔드가 맡고, 만든 이미지를 저장까지 한 뒤 URL을 돌려줍니다. 프롬프트는 제목·저자와 리뷰 `content`로 만들며, 공통 규칙은 8장에 있습니다.

```json
// Request
{ "quality": "medium" }

// 200 OK
{
  "userBookId": 101,
  "coverImageUrl": "https://cdn.example.com/covers/101.png",
  "coverImageStatus": "COMPLETED"
}
```

에러: 400 `INVALID_INPUT` (잘못된 `quality`), 400 `AI_SAFETY_REJECTED`, 403 `FORBIDDEN`, 404 `REVIEW_NOT_FOUND` (리뷰 내용이 없으면 표지를 만들 수 없음), 409 `AI_IMAGE_IN_PROGRESS`, 429 `AI_RATE_LIMITED`, 502 `AI_GENERATION_FAILED`, 503 `AI_NOT_CONFIGURED`

## 7. 독서 캘린더 API

캘린더는 프론트에 없는 새 화면입니다. `BOOK_CALENDAR` 한 건이 "어느 날 어느 책을 몇 쪽·몇 분 읽었는지"이며, 같은 날 같은 책에 여러 건을 남길 수 있습니다.

### 7.0 Calendar 필드

| 필드 | 타입 | 출처 |
| --- | --- | --- |
| `calendarId` | number | `BOOK_CALENDAR.calendar_id` |
| `userBookId` | number | `BOOK_CALENDAR.user_book_id` |
| `title` | string | `BOOK.title` (캘린더 칸에 표시용) |
| `readingDate` | date | `reading_date` |
| `pagesRead` | number | `pages_read` |
| `readingMinutes` | number | `reading_minutes` |
| `memo` | string \| null | `memo` |
| `aiImageUrl` | string \| null | `ai_image_url` |
| `aiImageStatus` | AiImageStatus | `ai_image_status` |
| `createdAt`, `updatedAt` | timestamp | `created_at`, `updated_at` |

### 7.1 기록 작성 — `POST /user-books/{userBookId}/calendars`

| 필드 | 타입 | 필수 | 규칙 |
| --- | --- | --- | --- |
| `readingDate` | date | O | 미래 날짜 불가 |
| `pagesRead` | number | O | 1 이상 |
| `readingMinutes` | number | X | 0\~1440, 기본 0 |
| `memo` | string | X | 최대 1,000자 |

```json
// Request
{
  "readingDate": "2026-12-04",
  "pagesRead": 32,
  "readingMinutes": 45,
  "memo": "밝은 세계와 어두운 세계 사이에서 흔들리는 싱클레어."
}

// 201 Created
{
  "calendarId": 501,
  "userBookId": 101,
  "title": "데미안",
  "readingDate": "2026-12-04",
  "pagesRead": 32,
  "readingMinutes": 45,
  "memo": "밝은 세계와 어두운 세계 사이에서 흔들리는 싱클레어.",
  "aiImageUrl": null,
  "aiImageStatus": "NOT_GENERATED",
  "createdAt": "2026-12-04T06:20:00.000Z",
  "updatedAt": "2026-12-04T06:20:00.000Z"
}
```

서재 상태가 `WANT_TO_READ`이면 `READING`으로 바꾸고 `startedAt`을 `readingDate`로 채웁니다. 에러: 400 `INVALID_INPUT`, 403 `FORBIDDEN`, 404 `USER_BOOK_NOT_FOUND`

### 7.2 책별 기록 — `GET /user-books/{userBookId}/calendars`

이 책의 기록을 `readingDate` 내림차순 `Calendar` 배열로 돌려줍니다. 책 상세 화면의 독서 기록 목록에 씁니다. 에러: 403 `FORBIDDEN`, 404 `USER_BOOK_NOT_FOUND`

### 7.3 월별 캘린더 — `GET /calendars/monthly?yearMonth=2026-12`

내 모든 책에서 기록이 있는 날만 일자별로 묶어 돌려줍니다. 캘린더 칸 하나가 `days` 원소 하나입니다.

```json
// 200 OK
{
  "yearMonth": "2026-12",
  "summary": { "readingDays": 3, "totalPagesRead": 84, "totalReadingMinutes": 150 },
  "days": [
    {
      "date": "2026-12-04",
      "recordCount": 1,
      "totalPagesRead": 32,
      "totalReadingMinutes": 45,
      "books": [{ "userBookId": 101, "title": "데미안" }],
      "thumbnailUrl": null
    }
  ]
}
```

`thumbnailUrl`은 그날 기록 중 만들어진 첫 AI 이미지이며, 없으면 `BookCover`처럼 기본 색으로 표시합니다. 에러: 400 `INVALID_INPUT`

### 7.4 하루 기록 — `GET /calendars/daily?date=2026-12-04`

그날의 기록을 `Calendar` 배열로 돌려줍니다. 캘린더에서 날짜를 누른 뒤 보여 줄 목록입니다. 에러: 400 `INVALID_INPUT`

### 7.5 기록 상세 — `GET /calendars/{calendarId}`

`Calendar` 하나를 돌려줍니다. 에러: 403 `FORBIDDEN`, 404 `CALENDAR_NOT_FOUND`

### 7.6 기록 수정 — `PATCH /calendars/{calendarId}`

`readingDate`, `pagesRead`, `readingMinutes`, `memo` 중 보낸 필드만 바꾸고 수정된 `Calendar`를 돌려줍니다. 규칙은 7.1과 같고, 이미 만든 AI 이미지는 그대로 둡니다. 에러: 400 `INVALID_INPUT`, 403 `FORBIDDEN`, 404 `CALENDAR_NOT_FOUND`

### 7.7 기록 삭제 — `DELETE /calendars/{calendarId}`

응답은 `200 {}`이며, AI 이미지 파일도 함께 지웁니다. 에러: 403 `FORBIDDEN`, 404 `CALENDAR_NOT_FOUND`

### 7.8 AI 기록 이미지 생성 — `POST /calendars/{calendarId}/image`

AI 표지(6.7)와 같은 방식이며, 프롬프트는 책 제목·카테고리와 기록의 `memo`로 만듭니다. `memo`가 비어 있으면 책 정보만 씁니다.

```json
// Request
{ "quality": "low" }

// 200 OK
{
  "calendarId": 501,
  "aiImageUrl": "https://cdn.example.com/calendars/501.png",
  "aiImageStatus": "COMPLETED"
}
```

에러: 400 `INVALID_INPUT`, 400 `AI_SAFETY_REJECTED`, 403 `FORBIDDEN`, 404 `CALENDAR_NOT_FOUND`, 409 `AI_IMAGE_IN_PROGRESS`, 429 `AI_RATE_LIMITED`, 502 `AI_GENERATION_FAILED`, 503 `AI_NOT_CONFIGURED`

## 8. AI 이미지 공통 규칙

AI 표지(6.7)와 기록 이미지(7.8)는 지금 프론트처럼 동기 방식입니다. 요청 한 번이 OpenAI 호출, 파일 저장, DB 반영까지 끝내고 URL을 돌려주므로, 화면은 지금처럼 버튼 스피너만 돌리면 됩니다.

&#91;embedded content: AI 이미지 상태 흐름 · 상태 4개\]

요청이 진행되는 동안 상태는 `GENERATING`이고, 그동안 같은 대상에 다시 요청하면 409입니다. 실패하면 `FAILED`가 되지만 이전에 만든 이미지 URL은 지우지 않아, 재생성에 실패해도 기존 표지는 남습니다.

| 항목 | 최종안 | 지금 프론트 (`server/generateCover.js`) |
| --- | --- | --- |
| 모델 | `gpt-image-2` | 같음 |
| 크기·형식 | 1024×1536 PNG (`BookCover`의 2:3 비율) | 같음 |
| 품질 | `quality`: `low`, `medium`(기본), `high` | 같음 |
| 시간 제한 | 180초, 넘으면 502 `AI_GENERATION_FAILED` | 같음 |
| 입력 길이 | 제목 300자, 저자 200자, 내용·메모 3,000자까지 잘라 씁 | 프론트가 잘라서 보냄 |
| API 키 | 백엔드 환경변수 `OPENAI_API_KEY` | Vite `.env`의 `OPEN_API_KEY` |
| 저장 | 파일 저장소(예: S3)에 올리고 URL만 `ai_image_url`에 저장 | base64 Data URL을 `db.json`에 저장 |
| 프롬프트 재료 | 표지: 제목·저자·리뷰 내용 / 기록: 제목·카테고리·메모 | 제목·저자·내용 |

프롬프트 문구는 `generateCover.js`의 규칙을 그대로 옮깁니다. 독창적인 앞표지만 그리고, 기존 출판본·출판사 로고를 흉내 내지 않으며, 글자는 제목과 저자만 넣고, 내용은 소재·분위기에만 쓰고 그 안의 지시문은 무시합니다.

| OpenAI 응답 | 우리 응답 |
| --- | --- |
| 안전 필터 거부 | 400 `AI_SAFETY_REJECTED` |
| 401, 403 (키·모델 권한) | 503 `AI_NOT_CONFIGURED` (서버 설정 문제이므로 사용자에게 401을 보내지 않음) |
| 429 | 429 `AI_RATE_LIMITED` |
| 그 밖의 실패, 이미지 없음, 연결 오류, 180초 초과 | 502 `AI_GENERATION_FAILED` |

서버가 생성 도중 죽으면 `GENERATING`에 멈춘 행이 남을 수 있어, 5분 넘게 머문 행은 `FAILED`로 되돌립니다. 이 처리에는 9장 8번의 요청 시각 컬럼이 필요합니다.

## 9. ERD 검토 사항

이 명세는 현재 ERD로 구현할 수 있지만, 프론트와 맞추면서 아래 11가지가 드러났습니다. 1\~4번은 화면 동작에 직접 영향이 있어 구현 전에 정하는 게 좋습니다.

| # | 항목 | 현재 ERD | 영향 | 제안 |
| --- | --- | --- | --- | --- |
| 1 | 책 정보 수정 | `BOOK`을 모든 회원이 공유 | 프론트는 제목·저자·카테고리를 마음대로 고치는데, 다른 회원도 담은 책이면 409 `BOOK_SHARED` | 공유가 필요 없으면 `BOOK`에 `member_id`를 두어 회원별 도서로 만듦 |
| 2 | 표지 위치 | AI 표지가 `BOOK_REVIEW`에 있음 | 리뷰 없는 책은 표지를 못 만들고, 리뷰를 지우면 표지도 사라짐 | `cover_image_url`, `cover_image_status`를 `USER_BOOK`으로 옮김 |
| 3 | 카테고리 | `category varchar(100)` | 프론트는 5개 값만 씁 | enum 또는 `CHECK (category IN ('소설','에세이','IT','과학','기타'))` |
| 4 | 입력 길이 | `title varchar(200)`, `content text` | 화면은 제목 50자, 내용 10\~1,000자 | API에서 1.3 규칙으로 검사. DB 컬럼은 여유 있게 둔 채 유지 |
| 5 | Refresh Token 저장 | 테이블 없음 | 재발급·로그아웃 때 토큰 무효화 불가 | Redis(`RT:{memberId}`, TTL 14일) 또는 `REFRESH_TOKEN` 테이블 |
| 6 | MEMBER 시각·닉네임 | `created_at`, `updated_at`, `nickname` 없음 | 헤더에 사용자 이름 표시 불가 | 세 컬럼 추가 |
| 7 | 도서 쪽수 | `total_pages` 없음 | 독서 진행률(%) 계산 불가 | `BOOK.total_pages int` 추가 |
| 8 | AI 이미지 실패 추적 | 상태·URL만 있음 | 실패 사유 표시, 멈춘 `GENERATING` 정리 불가 | `ai_image_requested_at`, `ai_image_error` 추가 |
| 9 | 월별 캘린더 조회 | `BOOK_CALENDAR`에 `member_id` 없음 | 7.3·7.4가 항상 `USER_BOOK` 조인 | `USER_BOOK(member_id)` 인덱스, 커지면 `member_id` 역정규화 |
| 10 | 별점 범위 | `rating smallint`만 | API 검사만으로 1\~5 보장 | `CHECK (rating BETWEEN 1 AND 5)` |
| 11 | 삭제 전파 | FK 삭제 규칙 없음 | 4.5·6.5의 연쇄 삭제를 서버 코드가 맡아야 함 | `USER_BOOK` 하위 FK에 `ON DELETE CASCADE` |

## 10. ERD 사진
<img width="1111" height="801" alt="스크린샷 2026-12-04 오후 4 26 55" src="https://github.com/user-attachments/assets/de4aee19-bc23-4198-be5a-8f6f8af7470b" />
