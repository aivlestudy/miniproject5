package com.team14.re_view.service;

import com.team14.re_view.domain.Book;
import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.Member;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;
import com.team14.re_view.dto.PublicUserBookResponse;
import com.team14.re_view.dto.UserBookCreateRequest;
import com.team14.re_view.dto.UserBookResponse;
import com.team14.re_view.dto.UserBookUpdateRequest;
import com.team14.re_view.repository.BookCalendarRepository;
import com.team14.re_view.repository.BookRepository;
import com.team14.re_view.repository.BookReviewRepository;
import com.team14.re_view.repository.MemberRepository;
import com.team14.re_view.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

// shortcut: 에러는 임시로 ResponseStatusException(상태 코드만 맞춤), 전역 예외 처리(BusinessException)가 머지되면 교체
@Service
@RequiredArgsConstructor
public class UserBookService {
    private final UserBookRepository userBookRepository;
    private final BookReviewRepository bookReviewRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    // 캘린더는 이 서비스의 getOwnedUserBook을 쓰므로, 여기서는 서비스가 아닌 저장소를 직접 씀 (순환 참조 방지)
    private final BookCalendarRepository bookCalendarRepository;

    // 6.1 책 꽂기 (9.6.2)
    @Transactional
    public UserBookResponse create(Long memberId, UserBookCreateRequest request) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        Book book = request.bookId() != null
                ? bookRepository.findById(request.bookId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "도서를 찾을 수 없습니다."))
                : findOrCreateBook(request.newBook());
        // 동시 요청은 UNIQUE (member_id, book_id) 위반으로 막힘 (지금은 500, 전역 예외 처리 때 409)
        if (userBookRepository.findByMember_IdAndBook_Id(memberId, book.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 서재에 있는 책입니다.");
        }

        UserBook userBook = new UserBook();
        userBook.setMember(member);
        userBook.setBook(book);
        changeStatus(userBook, request.readingStatus() != null ? request.readingStatus() : ReadingStatus.COMPLETED);
        userBookRepository.save(userBook);

        BookReview review = new BookReview();
        review.setUserBook(userBook);
        review.setRating(request.rating());
        review.setContent(request.content());
        bookReviewRepository.save(review);

        return UserBookResponse.from(userBook, review);
    }

    // 6.2 서가 목록: 리뷰·서재·도서를 쿼리 한 번으로
    @Transactional(readOnly = true)
    public List<UserBookResponse> findAll(Long memberId) {
        return bookReviewRepository.findByUserBook_Member_IdOrderByUserBook_CreatedAtDesc(memberId).stream()
                .map(review -> UserBookResponse.from(review.getUserBook(), review))
                .toList();
    }

    // 4.8 공개 서재(홈): 모든 회원(나 포함)의 읽는 중·완독 책, 서재에 꽂은 순으로 최신부터
    @Transactional(readOnly = true)
    public PublicUserBookResponse findPublic(int page, int size) {
        Sort newest = Sort.by(Sort.Order.desc("userBook.createdAt"), Sort.Order.desc("id"));
        return PublicUserBookResponse.from(bookReviewRepository.findByUserBook_ReadingStatusIn(
                List.of(ReadingStatus.READING, ReadingStatus.COMPLETED), PageRequest.of(page, size, newest)));
    }

    // 6.3 책 상세: 독서 기록 통계 포함
    @Transactional(readOnly = true)
    public UserBookResponse findById(Long memberId, Long userBookId) {
        UserBook userBook = getOwnedUserBook(memberId, userBookId);
        return UserBookResponse.from(userBook, getReview(userBookId), bookCalendarRepository.findStatsByUserBookId(userBookId));
    }

    // 6.4 수정: 보낸 필드만 바꿈
    @Transactional
    public UserBookResponse update(Long memberId, Long userBookId, UserBookUpdateRequest request) {
        UserBook userBook = getOwnedUserBook(memberId, userBookId);
        BookReview review = getReview(userBookId);

        if (request.rating() != null) {
            review.setRating(request.rating());
        }
        if (request.content() != null) {
            review.setContent(request.content());
        }
        if (request.readingStatus() != null) {
            if (request.readingStatus() == ReadingStatus.WANT_TO_READ && bookCalendarRepository.existsByUserBook_Id(userBookId)) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "독서 기록이 있는 책은 읽고 싶은 책으로 되돌릴 수 없습니다.");
            }
            changeStatus(userBook, request.readingStatus());
        }
        bookReviewRepository.flush(); // updatedAt이 응답에 반영되도록 먼저 UPDATE
        return UserBookResponse.from(userBook, review);
    }

    // 6.5 삭제: 리뷰·독서 기록은 DB CASCADE로 함께 삭제됨
    // shortcut: AI 이미지 파일 삭제는 D의 deleteImage(url)가 머지되면 bookCalendarRepository.findAiImageUrlsByUserBookId로 받아 호출
    @Transactional
    public void delete(Long memberId, Long userBookId) {
        userBookRepository.delete(getOwnedUserBook(memberId, userBookId));
    }

    // 9.6.2 새 도서: ISBN이 있으면 같은 ISBN 책을 재사용(입력한 제목·저자는 버림), 없으면 항상 새로 만듦
    private Book findOrCreateBook(UserBookCreateRequest.NewBook newBook) {
        String title = newBook.title().strip();
        String author = newBook.author().strip();
        if (newBook.isbn() == null || newBook.isbn().isBlank()) {
            return bookRepository.save(new Book(null, null, title, author, newBook.category(), null));
        }
        String isbn = Book.normalizeIsbn(newBook.isbn());
        if (isbn == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ISBN 형식이 올바르지 않습니다.");
        }
        bookRepository.insertIfIsbnAbsent(isbn, title, author, newBook.category().name());
        return bookRepository.findByIsbn(isbn).orElseThrow();
    }

    // 서재 항목 권한 확인 (내 서재·캘린더 공용): 없으면 404, 다른 회원의 서재면 403
    public UserBook getOwnedUserBook(Long memberId, Long userBookId) {
        UserBook userBook = userBookRepository.findById(userBookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "서재에 없는 책입니다."));
        if (!userBook.getMember().getId().equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "다른 회원의 서재에는 접근할 수 없습니다.");
        }
        return userBook;
    }

    // 리뷰는 책을 꽂을 때 반드시 만들어지므로 없으면 데이터 오류(500)
    private BookReview getReview(Long userBookId) {
        return bookReviewRepository.findByUserBook_Id(userBookId).orElseThrow();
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
