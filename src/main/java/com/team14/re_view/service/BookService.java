package com.team14.re_view.service;



import com.team14.re_view.domain.Book;
import com.team14.re_view.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;

    @Transactional(readOnly=true)
    public List<Book> findAll(){
        return bookRepository.findAll();
    }

    @Transactional(readOnly=true)
    public Book findById(Long id){
        return bookRepository.findById(id)
                .orElseThrow();
    }
}
