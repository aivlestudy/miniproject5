package com.team14.re_view.repository;

import com.team14.re_view.domain.BookCalendar;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface BookCalendarRepository extends JpaRepository<BookCalendar, Long> {
    List<BookCalendar> findByUserBook_IdOrderByReadingDateDescIdDesc(Long userBookId);

    // 월별·하루 캘린더: 회원의 모든 책에서 기간 안의 기록. 제목을 쓰므로 책까지 한 번에 가져옴
    @EntityGraph(attributePaths = "userBook.book")
    @Query("select c from BookCalendar c where c.userBook.member.id = :memberId"
            + " and c.readingDate between :from and :to order by c.readingDate, c.id")
    List<BookCalendar> findAllByMemberAndDateRange(Long memberId, LocalDate from, LocalDate to);
}
