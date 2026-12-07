package com.team14.re_view.service;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.Member;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;
import com.team14.re_view.dto.UserBookCreateRequest;
import com.team14.re_view.dto.UserBookResponse;
import com.team14.re_view.dto.UserBookUpdateRequest;
import com.team14.re_view.repository.BookRepository;
import com.team14.re_view.repository.BookReviewRepository;
import com.team14.re_view.repository.MemberRepository;
import com.team14.re_view.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserBookService {
    private final UserBookRepository userBookRepository;
    private final BookReviewRepository bookReviewRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public UserBookResponse create(Long memberId, UserBookCreateRequest request) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        Book book = bookRepository.findById(request.bookId()).orElseThrow();

        UserBook userBook = new UserBook();
        userBook.setMember(member);
        userBook.setBook(book);
        userBook.setReadingStatus(ReadingStatus.COMPLETED);
        userBook.setStartedAt(LocalDate.now());
        userBook.setCompletedAt(LocalDate.now());
        userBookRepository.save(userBook);

        BookReview review = new BookReview();
        review.setUserBook(userBook);
        review.setRating(request.rating());
        review.setContent(request.content());
        bookReviewRepository.save(review);

        return UserBookResponse.from(userBook, review);
    }

    @Transactional(readOnly = true)
    public List<UserBookResponse> findAll(Long memberId) {
        List<UserBook> userBooks = userBookRepository.findByMember_IdOrderByCreatedAtDesc(memberId);
        List<UserBookResponse> result = new ArrayList<>();
        for (UserBook userBook : userBooks) {
            BookReview review = bookReviewRepository.findByUserBook_Id(userBook.getId()).orElseThrow();
            result.add(UserBookResponse.from(userBook, review));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public UserBookResponse findById(Long memberId, Long userBookId) {
        UserBook userBook = userBookRepository.findByIdAndMember_Id(userBookId, memberId).orElseThrow();
        BookReview review = bookReviewRepository.findByUserBook_Id(userBookId).orElseThrow();
        return UserBookResponse.from(userBook, review);
    }

    @Transactional
    public UserBookResponse update(Long memberId, Long userBookId, UserBookUpdateRequest request) {
        UserBook userBook = userBookRepository.findByIdAndMember_Id(userBookId, memberId).orElseThrow();
        BookReview review = bookReviewRepository.findByUserBook_Id(userBookId).orElseThrow();

        if (request.rating() != null) {
            review.setRating(request.rating());
        }
        if (request.content() != null) {
            review.setContent(request.content());
        }
        if (request.readingStatus() != null) {
            changeStatus(userBook, request.readingStatus());
        }
        return UserBookResponse.from(userBook, review);
    }

    @Transactional
    public void delete(Long memberId, Long userBookId) {
        UserBook userBook = userBookRepository.findByIdAndMember_Id(userBookId, memberId).orElseThrow();
        userBookRepository.delete(userBook);
    }

    // 명세 6.4 날짜 규칙
    private void changeStatus(UserBook userBook, ReadingStatus status) {
        LocalDate today = LocalDate.now();
        userBook.setReadingStatus(status);
        if (status == ReadingStatus.WANT_TO_READ) {
            userBook.setStartedAt(null);
            userBook.setCompletedAt(null);
        } else if (status == ReadingStatus.READING) {
            if (userBook.getStartedAt() == null) {
                userBook.setStartedAt(today);
            }
            userBook.setCompletedAt(null);
        } else {
            if (userBook.getCompletedAt() == null) {
                userBook.setCompletedAt(today);
            }
            if (userBook.getStartedAt() == null) {
                userBook.setStartedAt(userBook.getCompletedAt());
            }
        }
    }
}
