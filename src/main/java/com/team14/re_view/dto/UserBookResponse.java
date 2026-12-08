package com.team14.re_view.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.team14.re_view.domain.AiImageStatus;
import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.Category;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;

import java.time.LocalDate;
import java.time.Instant;

// ERD.md 6.0 UserBook. stats는 상세(6.3)에만 있음
public record UserBookResponse(
        Long userBookId,
        Long bookId,
        String isbn,
        String title,
        String author,
        Category category,
        ReadingStatus readingStatus,
        LocalDate startedAt,
        LocalDate completedAt,
        Integer rating,
        String content,
        // 6.0 · 6.6 서재 응답: 표지가 있으면 Storage 공개 URL, 없으면 null.
        String coverImageUrl,
        AiImageStatus coverImageStatus,
        Instant createdAt,
        Instant updatedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        ReadingStatsResponse stats
) {
    public static UserBookResponse from(UserBook userBook, BookReview review) {
        return from(userBook, review, null);
    }

    public static UserBookResponse from(UserBook userBook, BookReview review, ReadingStatsResponse stats) {
        Book book = userBook.getBook();
        // 리뷰만 고치면 USER_BOOK 행은 UPDATE되지 않으므로 둘 중 늦은 시각 (6.0: 리뷰를 고칠 때도 갱신)
        Instant updatedAt = review.getUpdatedAt().isAfter(userBook.getUpdatedAt())
                ? review.getUpdatedAt() : userBook.getUpdatedAt();
        return new UserBookResponse(
                userBook.getId(),
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthor(),
                book.getCategory(),
                userBook.getReadingStatus(),
                userBook.getStartedAt(),
                userBook.getCompletedAt(),
                review.getRating(),
                review.getContent(),
                userBook.getCoverImageUrl(),
                userBook.getCoverImageStatus(),
                userBook.getCreatedAt(),
                updatedAt,
                stats
        );
    }
}
