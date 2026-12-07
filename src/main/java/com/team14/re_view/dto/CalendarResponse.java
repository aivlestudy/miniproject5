package com.team14.re_view.dto;

import com.team14.re_view.domain.AiImageStatus;
import com.team14.re_view.domain.BookCalendar;

import java.time.LocalDate;
import java.time.LocalDateTime;

// ERD.md 7.0 Calendar 필드
public record CalendarResponse(
        Long calendarId,
        Long userBookId,
        String title,
        LocalDate readingDate,
        Integer pagesRead,
        Integer readingMinutes,
        String memo,
        String aiImageUrl,
        AiImageStatus aiImageStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CalendarResponse from(BookCalendar calendar) {
        return new CalendarResponse(
                calendar.getId(),
                calendar.getUserBook().getId(),
                calendar.getUserBook().getBook().getTitle(),
                calendar.getReadingDate(),
                calendar.getPagesRead(),
                calendar.getReadingMinutes(),
                calendar.getMemo(),
                calendar.getAiImageUrl(),
                calendar.getAiImageStatus(),
                calendar.getCreatedAt(),
                calendar.getUpdatedAt()
        );
    }
}
