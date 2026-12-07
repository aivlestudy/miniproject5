package com.team14.re_view.dto;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.Category;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record UserBookResponse(
        Long userBookId,
        Long bookId,
        String title,
        String author,
        Category category,
        ReadingStatus readingStatus,
        LocalDate startedAt,
        LocalDate completedAt,
        Integer rating,
        String content,
        String coverImageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserBookResponse from(UserBook userBook, BookReview review) {
        Book book = userBook.getBook();
        return new UserBookResponse(
                userBook.getId(),
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getCategory(),
                userBook.getReadingStatus(),
                userBook.getStartedAt(),
                userBook.getCompletedAt(),
                review.getRating(),
                review.getContent(),
                userBook.getCoverImageUrl(),
                userBook.getCreatedAt(),
                userBook.getUpdatedAt()
        );
    }
}
