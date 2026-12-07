package com.team14.re_view.controller;

import com.team14.re_view.domain.Category;
import com.team14.re_view.dto.BookResponse;
import com.team14.re_view.dto.BookSearchResponse;
import com.team14.re_view.service.BookService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/books")
public class BookController {
    private final BookService bookService;

    // 예: /books?keyword=데미안&page=0&size=20
    @GetMapping
    public BookSearchResponse search(@RequestParam(required = false) String isbn,
                                     @RequestParam(required = false) String title,
                                     @RequestParam(required = false) String author,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Category category,
                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bookService.search(isbn, title, author, keyword, category, page, size);
    }

    @GetMapping("/{bookId}")
    public BookResponse findById(@AuthenticationPrincipal Long memberId, @PathVariable Long bookId) {
        return bookService.findById(memberId, bookId);
    }
}
