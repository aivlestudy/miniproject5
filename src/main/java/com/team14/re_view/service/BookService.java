package com.team14.re_view.service;



import com.team14.re_view.domain.Book;
import com.team14.re_view.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
                // shortcut: 임시 ResponseStatusException, A의 BusinessException(ErrorCode.BOOK_NOT_FOUND)가 머지되면 교체
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다."));
    }
}
