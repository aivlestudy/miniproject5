package com.team14.re_view.repository;

import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.ReadingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookReviewRepository extends JpaRepository<BookReview, Long> {
    Optional<BookReview> findByUserBook_Id(Long userBookId);

    // 6.2 서가 목록: 서재·도서를 함께 가져와 책마다 쿼리가 나가지 않게 함
    @EntityGraph(attributePaths = {"userBook", "userBook.book"})
    List<BookReview> findByUserBook_Member_IdOrderByUserBook_CreatedAtDesc(Long memberId);

    // 4.8 공개 서재: 회원·서재·도서를 함께 가져옴 (모두 to-one이라 페이지는 DB에서 나눔)
    @EntityGraph(attributePaths = {"userBook", "userBook.book", "userBook.member"})
    Page<BookReview> findByUserBook_ReadingStatusIn(Collection<ReadingStatus> statuses, Pageable pageable);
}
