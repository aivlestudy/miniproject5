package com.team14.re_view.dto;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.Category;

import java.time.LocalDateTime;

// ERD.md 5.2 도서 상세. userBookId: 내 서재에 이 책이 있으면 그 ID, 없으면 null
public record BookResponse(
        Long bookId,
        String isbn,
        String title,
        String author,
        Category category,
        Long userBookId,
        LocalDateTime createdAt
) {
    public static BookResponse of(Book book, Long userBookId) {
        return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(),
                book.getCategory(), userBookId, book.getCreatedAt());
    }
}
