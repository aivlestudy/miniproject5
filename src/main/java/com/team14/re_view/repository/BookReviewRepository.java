package com.team14.re_view.repository;

import com.team14.re_view.domain.BookReview;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookReviewRepository extends JpaRepository<BookReview, Long> {
    Optional<BookReview> findByUserBook_Id(Long userBookId);

    // 6.2 서가 목록: 서재·도서를 함께 가져와 책마다 쿼리가 나가지 않게 함
    @EntityGraph(attributePaths = {"userBook", "userBook.book"})
    List<BookReview> findByUserBook_Member_IdOrderByUserBook_CreatedAtDesc(Long memberId);
}
