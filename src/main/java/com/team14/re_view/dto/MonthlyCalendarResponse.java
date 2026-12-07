package com.team14.re_view.dto;

import com.team14.re_view.domain.BookCalendar;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

// ERD.md 7.3: 기록이 있는 날만 일자별로 묶음. 캘린더 칸 하나 = days 원소 하나
public record MonthlyCalendarResponse(YearMonth yearMonth, Summary summary, List<Day> days) {

    public record Summary(int readingDays, int totalPagesRead, int totalReadingMinutes) {
    }

    public record Day(LocalDate date, int recordCount, int totalPagesRead, int totalReadingMinutes,
                      List<BookRef> books, String thumbnailUrl) {
    }

    public record BookRef(Long userBookId, String title) {
    }

    // records는 읽은 날짜, 기록 ID 오름차순이어야 함 (Repository 정렬)
    public static MonthlyCalendarResponse of(YearMonth yearMonth, List<BookCalendar> records) {
        Map<LocalDate, List<BookCalendar>> byDate = records.stream()
                .collect(Collectors.groupingBy(BookCalendar::getReadingDate, LinkedHashMap::new, Collectors.toList()));

        List<Day> days = byDate.entrySet().stream()
                .map(e -> toDay(e.getKey(), e.getValue()))
                .toList();

        Summary summary = new Summary(
                days.size(),
                days.stream().mapToInt(Day::totalPagesRead).sum(),
                days.stream().mapToInt(Day::totalReadingMinutes).sum());
        return new MonthlyCalendarResponse(yearMonth, summary, days);
    }

    private static Day toDay(LocalDate date, List<BookCalendar> records) {
        List<BookRef> books = records.stream()
                .map(c -> new BookRef(c.getUserBook().getId(), c.getUserBook().getBook().getTitle()))
                .distinct()
                .toList();
        // 그날 기록 중 만들어진 첫 AI 이미지, 없으면 null (프론트가 기본 색으로 표시)
        String thumbnailUrl = records.stream()
                .map(BookCalendar::getAiImageUrl)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        return new Day(date, records.size(),
                records.stream().mapToInt(BookCalendar::getPagesRead).sum(),
                records.stream().mapToInt(BookCalendar::getReadingMinutes).sum(),
                books, thumbnailUrl);
    }
}
