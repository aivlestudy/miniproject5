package com.team14.re_view.dto;

// ERD.md 4.4·4.6 readingSummary: USER_BOOK.reading_status별 개수
public record ReadingSummaryResponse(
        Long wantToReadCount,
        Long readingCount,
        Long completedCount
) {
}
