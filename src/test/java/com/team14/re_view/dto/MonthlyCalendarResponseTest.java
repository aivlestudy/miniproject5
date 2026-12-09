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
    static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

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

        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records, List.of(), TODAY);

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

        MonthlyCalendarResponse.Day dec4 = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records, List.of(), TODAY).days().get(0);

        assertThat(dec4.thumbnailUrl()).isEqualTo("https://img/cover-102.png");
        assertThat(dec4.books().get(1).coverImageUrl()).isEqualTo("https://img/cover-102.png");
    }

    @Test
    void 기록이_없는_달은_빈_목록과_0() {
        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 11), List.of(), List.of(), TODAY);

        assertThat(res.days()).isEmpty();
        assertThat(res.summary()).isEqualTo(new MonthlyCalendarResponse.Summary(0, 0, 0));
    }

    @Test
    void 읽은_기간의_매일에_표시하고_읽은_날_수에는_넣지_않는다() {
        UserBook demian = userBook(101L, "데미안");      // 11/20 시작, 12/4 완독
        demian.setStartedAt(LocalDate.of(2026, 11, 20));
        demian.setCompletedAt(LocalDate.of(2026, 12, 4));
        UserBook cleanCode = userBook(102L, "클린 코드"); // 12/10 시작, 읽는 중 (오늘 12/12)
        cleanCode.setStartedAt(LocalDate.of(2026, 12, 10));
        List<BookCalendar> records = List.of(record(demian, 4, 30, 40, null));

        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), records,
                List.of(demian, cleanCode), TODAY);

        assertThat(res.summary()).isEqualTo(new MonthlyCalendarResponse.Summary(1, 30, 40)); // 기록 있는 날만
        // 데미안 12/1~12/4 (11월분은 잘림), 클린 코드 12/10~오늘(12/12). 미래 날짜는 없음
        assertThat(res.days()).extracting(MonthlyCalendarResponse.Day::date).containsExactly(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11),
                LocalDate.of(2026, 12, 12));

        var demianRef = new MonthlyCalendarResponse.BookRef(101L, "데미안", null);
        var cleanCodeRef = new MonthlyCalendarResponse.BookRef(102L, "클린 코드", null);

        MonthlyCalendarResponse.Day dec1 = res.days().get(0);  // 기록 없이 읽는 중 표시만 있는 날
        assertThat(dec1.recordCount()).isZero();
        assertThat(dec1.books()).isEmpty();
        assertThat(dec1.thumbnailUrl()).isNull();
        assertThat(dec1.startedBooks()).isEmpty();             // 시작일은 11월
        assertThat(dec1.readingBooks()).containsExactly(demianRef);

        MonthlyCalendarResponse.Day dec4 = res.days().get(3);
        assertThat(dec4.recordCount()).isEqualTo(1);
        assertThat(dec4.readingBooks()).containsExactly(demianRef);   // 완독일도 읽은 기간에 포함
        assertThat(dec4.completedBooks()).containsExactly(demianRef);

        MonthlyCalendarResponse.Day dec10 = res.days().get(4);
        assertThat(dec10.startedBooks()).containsExactly(cleanCodeRef);
        assertThat(dec10.readingBooks()).containsExactly(cleanCodeRef);
        assertThat(dec10.completedBooks()).isEmpty();
    }

    @Test
    void 읽고_싶은_책과_기간이_이_달_밖인_책은_표시하지_않는다() {
        UserBook wantToRead = userBook(101L, "데미안");   // 시작일 없음
        UserBook lastMonth = userBook(102L, "클린 코드"); // 11월에 시작해서 11월에 완독
        lastMonth.setStartedAt(LocalDate.of(2026, 11, 1));
        lastMonth.setCompletedAt(LocalDate.of(2026, 11, 30));

        MonthlyCalendarResponse res = MonthlyCalendarResponse.of(YearMonth.of(2026, 12), List.of(),
                List.of(wantToRead, lastMonth), TODAY);

        assertThat(res.days()).isEmpty();
    }
}
