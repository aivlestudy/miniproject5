package com.team14.re_view.dto;

import java.time.LocalDate;

// ERD.md 6.3 서재 상세의 stats. 기록이 없으면 0, 0, 0, null
public record ReadingStatsResponse(
        Long recordCount,
        Long totalPagesRead,
        Long totalReadingMinutes,
        LocalDate lastReadDate
) {
}
