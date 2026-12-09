package com.team14.re_view.dto;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.BookCalendar;
import com.team14.re_view.domain.UserBook;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyCalendarResponseTest {

    UserBook userBook(Long id, String title) {
        Book book = new Book();
        book.setTitle(title);
        UserBook userBook = new UserBook();
        userBook.setId(id);
        userBook.setBook(book);
        return userBook;
    }

    BookCalendar record(UserBook userBook, int day, int pages, int minutes, String imageUrl) {
        BookCalendar c = new BookCalendar();
        c.setUserBook(userBook);
        c.setReadingDate(LocalDate.of(2026, 12, day));
        c.setPagesRead(pages);
        c.setReadingMinutes(minutes);
        c.setAiImageUrl(imageUrl);
        return c;
    }

    @Test
    void 기록이_있는_날만_일자별로_묶고_월_합계를_낸다() {
        UserBook demian = userBook(101L, "데미안");
        UserBook cleanCode = userBook(102L, "클린 코드");
        List<BookCalendar> records = List.of(  // Repository 정렬과 같이 날짜·ID 오름차순
                record(demian, 4, 32, 45, null),
                record(cleanCode, 4, 10, 20, "https://img/2.png"),
                record(demian, 4, 8, 10, "https://img/3.png"),
                record(demian, 10, 20, 0, null));

        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records, List.of());

        assertThat(res.summary()).isEqualTo(new MonthlyCalendarResponse.Summary(2, 70, 75));
        assertThat(res.days()).hasSize(2);

        MonthlyCalendarResponse.Day dec4 = res.days().get(0);
        assertThat(dec4.date()).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(dec4.recordCount()).isEqualTo(3);
        assertThat(dec4.totalPagesRead()).isEqualTo(50);
        assertThat(dec4.totalReadingMinutes()).isEqualTo(75);
        assertThat(dec4.books()).containsExactly(   // 같은 책은 한 번만, 처음 나온 순서
                new MonthlyCalendarResponse.BookRef(101L, "데미안", null),
                new MonthlyCalendarResponse.BookRef(102L, "클린 코드", null));
        assertThat(dec4.thumbnailUrl()).isEqualTo("https://img/2.png"); // 그날 첫 AI 이미지

        assertThat(res.days().get(1).thumbnailUrl()).isNull();
    }

    @Test
    void AI_기록_이미지가_없으면_그날_읽은_책의_AI_표지를_썸네일로() {
        UserBook demian = userBook(101L, "데미안");
        UserBook cleanCode = userBook(102L, "클린 코드");
        cleanCode.setCoverImageUrl("https://img/cover-102.png");
        List<BookCalendar> records = List.of(
                record(demian, 4, 10, 10, null),
                record(cleanCode, 4, 10, 10, null));

        MonthlyCalendarResponse.Day dec4 = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records, List.of()).days().get(0);

        assertThat(dec4.thumbnailUrl()).isEqualTo("https://img/cover-102.png");
        assertThat(dec4.books().get(1).coverImageUrl()).isEqualTo("https://img/cover-102.png");
    }

    @Test
    void 기록이_없는_달은_빈_목록과_0() {
        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 11), List.of(), List.of());

        assertThat(res.days()).isEmpty();
        assertThat(res.periods()).isEmpty();
        assertThat(res.summary()).isEqualTo(new MonthlyCalendarResponse.Summary(0, 0, 0));
    }

    @Test
    void 읽은_기간은_날짜_칸과_별도로_시작일_완독일을_그대로_내려준다() {
        UserBook demian = userBook(101L, "데미안");      // 11/20 시작, 12/4 완독
        demian.setStartedAt(LocalDate.of(2026, 11, 20));
        demian.setCompletedAt(LocalDate.of(2026, 12, 4));
        UserBook cleanCode = userBook(102L, "클린 코드"); // 12/10 시작, 읽는 중
        cleanCode.setStartedAt(LocalDate.of(2026, 12, 10));
        List<BookCalendar> records = List.of(record(demian, 4, 30, 40, null));

        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records, List.of(demian, cleanCode));

        assertThat(res.periods()).containsExactly(
                new MonthlyCalendarResponse.Period(101L, "데미안", null, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 4)),
                new MonthlyCalendarResponse.Period(102L, "클린 코드", null, LocalDate.of(2026, 12, 10), null));
        // 날짜 칸·합계는 기록만으로 계산 (기간 때문에 칸이 늘지 않음)
        assertThat(res.days()).extracting(MonthlyCalendarResponse.Day::date).containsExactly(LocalDate.of(2026, 12, 4));
        assertThat(res.summary()).isEqualTo(new MonthlyCalendarResponse.Summary(1, 30, 40));
    }
}
