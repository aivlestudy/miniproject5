package com.team14.re_view.service;

import com.team14.re_view.exception.BookNotFoundException;
import com.team14.re_view.exception.ErrorCode;
import com.team14.re_view.repository.BookRepository;
import com.team14.re_view.repository.UserBookRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class BookServiceTest {
    BookRepository bookRepository = mock(BookRepository.class);
    UserBookRepository userBookRepository = mock(UserBookRepository.class);
    BookService service = new BookService(bookRepository, userBookRepository);

    @Test
    void 도서_상세에서_도서가_없으면_BookNotFoundException() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L, 99L))
                .isInstanceOfSatisfying(BookNotFoundException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.BOOK_NOT_FOUND));
        verifyNoInteractions(userBookRepository);
    }
}
