package com.team14.re_view.repository;

import com.team14.re_view.domain.BookReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookReviewRepository extends JpaRepository<BookReview, Long> {
    Optional<BookReview> findByUserBook_Id(Long userBookId);
}
