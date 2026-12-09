package com.team14.re_view.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import com.team14.re_view.domain.UserBook;
import com.team14.re_view.dto.ReadingSummaryResponse;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserBookRepository extends JpaRepository<UserBook, Long> {
    Optional<UserBook> findByMember_IdAndBook_Id(Long memberId, Long bookId);

    // 6.4~6.6 서재 수정·삭제: 같은 항목의 표지 교체와 삭제를 순서대로 처리한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ub from UserBook ub where ub.id = :id")
    Optional<UserBook> findForUpdate(Long id);

    // 4.4·4.6 독서 상태별 권수 (서재가 비어 있으면 0, 0, 0)
    // enum 상수와 바로 비교하면 Hibernate가 없는 PG 타입(readingstatus)으로 캐스트해서 문자열로 비교
    @Query("select new com.team14.re_view.dto.ReadingSummaryResponse("
            + "count(case when cast(ub.readingStatus as String) = 'WANT_TO_READ' then 1 end), "
            + "count(case when cast(ub.readingStatus as String) = 'READING' then 1 end), "
            + "count(case when cast(ub.readingStatus as String) = 'COMPLETED' then 1 end))"
            + " from UserBook ub where ub.member.id = :memberId")
    ReadingSummaryResponse countByReadingStatus(Long memberId);

    // 7.3 월별 캘린더 periods: 시작~완독(읽는 중이면 완독일 없음) 기간이 from~to와 겹치는 회원의 서재 항목, 시작일 순
    // 읽고 싶은 책은 시작일이 없어 빠짐. 제목을 쓰므로 책까지 한 번에 가져옴
    @EntityGraph(attributePaths = "book")
    @Query("select ub from UserBook ub where ub.member.id = :memberId and ub.startedAt <= :to"
            + " and (ub.completedAt is null or ub.completedAt >= :from) order by ub.startedAt, ub.id")
    List<UserBook> findReadingPeriodOverlapping(Long memberId, LocalDate from, LocalDate to);
}
