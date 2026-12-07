package com.team14.re_view.controller;

import com.team14.re_view.domain.Book;
import com.team14.re_view.repository.BookRepository;
import com.team14.re_view.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/books")
public class BookController {
    private final BookService bookService;

    @GetMapping
    public List<Book> getAll(){
        return bookService.findAll();
    }

    @GetMapping("/{book_id}")
    public Book getBook(@PathVariable("book_id") Long bookId){
        return bookService.findById(bookId);
    }
}
