package com.team14.re_view.dto;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.Category;
import org.springframework.data.domain.Page;

import java.util.List;

// ERD.md 5.1 도서 검색 (페이지 응답)
public record BookSearchResponse(List<Item> content, int page, int size, long totalElements, int totalPages,
                                 boolean hasNext) {

    public record Item(Long bookId, String isbn, String title, String author, Category category) {
    }

    public static BookSearchResponse from(Page<Book> page) {
        List<Item> content = page.getContent().stream()
                .map(b -> new Item(b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(), b.getCategory()))
                .toList();
        return new BookSearchResponse(content, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.hasNext());
    }
}
