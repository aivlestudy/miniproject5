package com.team14.re_view.repository;

import com.team14.re_view.domain.BookCalendar;
import com.team14.re_view.dto.ReadingStatsResponse;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookCalendarRepository extends JpaRepository<BookCalendar, Long> {
    List<BookCalendar> findByUserBook_IdOrderByReadingDateDescIdDesc(Long userBookId);

    // 월별·하루 캘린더: 회원의 모든 책에서 기간 안의 기록. 제목을 쓰므로 책까지 한 번에 가져옴
    @EntityGraph(attributePaths = "userBook.book")
    @Query("select c from BookCalendar c where c.userBook.member.id = :memberId"
            + " and c.readingDate between :from and :to order by c.readingDate, c.id")
    List<BookCalendar> findAllByMemberAndDateRange(Long memberId, LocalDate from, LocalDate to);

    // 서재 항목 하나의 독서 통계를 쿼리 한 번으로 집계. 기록이 없어도 한 행(0, 0, 0, null)이 나옴
    @Query("select new com.team14.re_view.dto.ReadingStatsResponse("
            + "count(c), coalesce(sum(c.pagesRead), 0L), coalesce(sum(c.readingMinutes), 0L), max(c.readingDate))"
            + " from BookCalendar c where c.userBook.id = :userBookId")
    ReadingStatsResponse findStatsByUserBookId(Long userBookId);

    boolean existsByUserBook_Id(Long userBookId);

    // 6.5 서재 삭제 때 기록 이미지 파일 정리용 (폴더가 calendarId라 id도 필요)
    List<BookCalendar> findByUserBook_IdAndAiImageUrlIsNotNull(Long userBookId);

    // 7.6·7.7 수정·삭제: 같은 기록의 이미지 교체와 삭제를 순서대로 처리
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BookCalendar c where c.id = :id")
    Optional<BookCalendar> findForUpdate(Long id);
}
