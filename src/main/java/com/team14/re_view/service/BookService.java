package com.team14.re_view.service;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.Category;
import com.team14.re_view.dto.BookResponse;
import com.team14.re_view.dto.BookSearchResponse;
import com.team14.re_view.repository.BookRepository;
import com.team14.re_view.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

// shortcut: 에러는 임시로 ResponseStatusException(상태 코드만 맞춤), A의 BusinessException(ErrorCode.X)가 머지되면 교체
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository bookRepository;
    private final UserBookRepository userBookRepository;

    public BookSearchResponse search(String isbn, String title, String author, String keyword, Category category,
                                     int page, int size) {
        String normalizedIsbn = null;
        if (StringUtils.hasText(isbn)) {
            normalizedIsbn = Book.normalizeIsbn(isbn);
            if (normalizedIsbn == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ISBN 형식이 올바르지 않습니다.");
            }
        }
        return BookSearchResponse.from(bookRepository.search(normalizedIsbn, blankToNull(title), blankToNull(author),
                blankToNull(keyword), category == null ? null : category.name(), PageRequest.of(page, size)));
    }

    public BookResponse findById(Long memberId, Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다."));
        Long userBookId = userBookRepository.findByMember_IdAndBook_Id(memberId, bookId)
                .map(ub -> ub.getId())
                .orElse(null);
        return BookResponse.of(book, userBookId);
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s : null;
    }
}
