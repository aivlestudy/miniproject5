package com.team14.re_view.controller;

import com.team14.re_view.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class BookController {
    private final BookRepository bookRepository;

}
