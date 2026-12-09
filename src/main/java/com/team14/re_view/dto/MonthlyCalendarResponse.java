package com.team14.re_view.dto;

import com.team14.re_view.domain.BookCalendar;
import com.team14.re_view.domain.UserBook;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// ERD.md 7.3: 기록이 있는 날과 책을 읽은 기간(시작~완독, 읽는 중이면 오늘까지)을 일자별로 묶음. 캘린더 칸 하나 = days 원소 하나
public record MonthlyCalendarResponse(YearMonth yearMonth, Summary summary, List<Day> days) {

    // readingDays: 독서 기록이 있는 날만 셈 (읽는 기간 표시만 있는 날은 제외)
    public record Summary(int readingDays, int totalPagesRead, int totalReadingMinutes) {
    }

    public record Day(LocalDate date, int recordCount, int totalPagesRead, int totalReadingMinutes,
                      List<BookRef> books, String thumbnailUrl,
                      List<BookRef> startedBooks, List<BookRef> readingBooks, List<BookRef> completedBooks) {
    }

    // coverImageUrl: 서재의 AI 표지(USER_BOOK.cover_image_url), 없으면 null
    public record BookRef(Long userBookId, String title, String coverImageUrl) {
        static BookRef of(UserBook userBook) {
            return new BookRef(userBook.getId(), userBook.getBook().getTitle(), userBook.getCoverImageUrl());
        }
    }

    // records는 읽은 날짜, 기록 ID 오름차순이어야 함 (Repository 정렬)
    // userBooks: 읽은 기간이 이 달과 겹치는 서재 항목. today: 읽는 중인 책의 기간 끝
    public static MonthlyCalendarResponse of(YearMonth yearMonth, List<BookCalendar> records,
                                             List<UserBook> userBooks, LocalDate today) {
        Map<LocalDate, List<BookCalendar>> byDate = records.stream()
                .collect(Collectors.groupingBy(BookCalendar::getReadingDate));
        Map<LocalDate, List<BookRef>> started = byDateIn(yearMonth, userBooks, UserBook::getStartedAt);
        Map<LocalDate, List<BookRef>> completed = byDateIn(yearMonth, userBooks, UserBook::getCompletedAt);
        Map<LocalDate, List<BookRef>> reading = userBooks.stream()
                .flatMap(ub -> readingDates(ub, yearMonth, today).map(date -> Map.entry(date, BookRef.of(ub))))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        TreeSet<LocalDate> dates = new TreeSet<>(byDate.keySet());
        dates.addAll(started.keySet());
        dates.addAll(completed.keySet());
        dates.addAll(reading.keySet());

        List<Day> days = dates.stream()
                .map(date -> toDay(date, byDate.getOrDefault(date, List.of()),
                        started.getOrDefault(date, List.of()), reading.getOrDefault(date, List.of()),
                        completed.getOrDefault(date, List.of())))
                .toList();

        Summary summary = new Summary(
                (int) days.stream().filter(d -> d.recordCount() > 0).count(),
                days.stream().mapToInt(Day::totalPagesRead).sum(),
                days.stream().mapToInt(Day::totalReadingMinutes).sum());
        return new MonthlyCalendarResponse(yearMonth, summary, days);
    }

    // 시작일·완독일이 이 달인 책만 (기간만 이 달과 겹쳐 조회된 책은 걸러냄)
    private static Map<LocalDate, List<BookRef>> byDateIn(YearMonth yearMonth, List<UserBook> userBooks,
                                                          Function<UserBook, LocalDate> date) {
        return userBooks.stream()
                .filter(ub -> date.apply(ub) != null && YearMonth.from(date.apply(ub)).equals(yearMonth))
                .collect(Collectors.groupingBy(date, Collectors.mapping(BookRef::of, Collectors.toList())));
    }

    // 시작일~완독일(읽는 중이면 오늘) 중 이 달에 든 날짜. 시작일이 없으면(읽고 싶은 책) 없음
    private static Stream<LocalDate> readingDates(UserBook userBook, YearMonth yearMonth, LocalDate today) {
        if (userBook.getStartedAt() == null) return Stream.empty();
        LocalDate end = userBook.getCompletedAt() != null ? userBook.getCompletedAt() : today;
        LocalDate first = max(userBook.getStartedAt(), yearMonth.atDay(1));
        LocalDate last = min(end, yearMonth.atEndOfMonth());
        return last.isBefore(first) ? Stream.empty() : first.datesUntil(last.plusDays(1));
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static Day toDay(LocalDate date, List<BookCalendar> records, List<BookRef> startedBooks,
                             List<BookRef> readingBooks, List<BookRef> completedBooks) {
        List<BookRef> books = records.stream()
                .map(c -> BookRef.of(c.getUserBook()))
                .distinct()
                .toList();
        // 그날 첫 AI 기록 이미지 → 그날 읽은 책 중 첫 AI 표지 → 없으면 null (프론트가 기본 색으로 표시)
        String thumbnailUrl = Stream.concat(
                        records.stream().map(BookCalendar::getAiImageUrl),
                        books.stream().map(BookRef::coverImageUrl))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        return new Day(date, records.size(),
                records.stream().mapToInt(BookCalendar::getPagesRead).sum(),
                records.stream().mapToInt(BookCalendar::getReadingMinutes).sum(),
                books, thumbnailUrl, startedBooks, readingBooks, completedBooks);
    }
}
