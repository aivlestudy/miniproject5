package com.team14.re_view.service;

import com.team14.re_view.domain.BookCalendar;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;
import com.team14.re_view.dto.CalendarCreateRequest;
import com.team14.re_view.dto.CalendarResponse;
import com.team14.re_view.dto.CalendarUpdateRequest;
import com.team14.re_view.dto.MonthlyCalendarResponse;
import com.team14.re_view.dto.ReadingStatsResponse;
import com.team14.re_view.repository.BookCalendarRepository;
import com.team14.re_view.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

// shortcut: 에러는 임시로 ResponseStatusException(상태 코드만 맞춤), 3일차 BusinessException(ErrorCode.X)가 머지되면 교체
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookCalendarService {
    private final BookCalendarRepository bookCalendarRepository;
    private final UserBookRepository userBookRepository;

    // 7.1 기록 작성
    @Transactional
    public CalendarResponse create(Long memberId, Long userBookId, CalendarCreateRequest request) {
        UserBook userBook = getOwnedUserBook(memberId, userBookId);

        BookCalendar calendar = new BookCalendar();
        calendar.setUserBook(userBook);
        calendar.setReadingDate(request.readingDate());
        calendar.setPagesRead(request.pagesRead());
        if (request.readingMinutes() != null) {
            calendar.setReadingMinutes(request.readingMinutes());
        }
        calendar.setMemo(request.memo());

        // 읽고 싶은 책에 기록을 남기면 읽는 중으로 바꾸고 시작일을 기록 날짜로 채움
        if (userBook.getReadingStatus() == ReadingStatus.WANT_TO_READ) {
            userBook.setReadingStatus(ReadingStatus.READING);
            userBook.setStartedAt(request.readingDate());
        }
        return CalendarResponse.from(bookCalendarRepository.save(calendar));
    }

    // 7.2 책별 기록: 읽은 날짜 내림차순
    public List<CalendarResponse> findByUserBook(Long memberId, Long userBookId) {
        getOwnedUserBook(memberId, userBookId);
        return bookCalendarRepository.findByUserBook_IdOrderByReadingDateDescIdDesc(userBookId).stream()
                .map(CalendarResponse::from)
                .toList();
    }

    // 7.3 월별 캘린더
    public MonthlyCalendarResponse findMonthly(Long memberId, YearMonth yearMonth) {
        List<BookCalendar> records = bookCalendarRepository.findAllByMemberAndDateRange(
                memberId, yearMonth.atDay(1), yearMonth.atEndOfMonth());
        return MonthlyCalendarResponse.of(yearMonth, records);
    }

    // 7.4 하루 기록
    public List<CalendarResponse> findDaily(Long memberId, LocalDate date) {
        return bookCalendarRepository.findAllByMemberAndDateRange(memberId, date, date).stream()
                .map(CalendarResponse::from)
                .toList();
    }

    // 7.5 기록 상세
    public CalendarResponse findById(Long memberId, Long calendarId) {
        return CalendarResponse.from(getOwnedCalendar(memberId, calendarId));
    }

    // 7.6 기록 수정: null이 아닌 필드만 반영, AI 이미지는 그대로 둠
    @Transactional
    public CalendarResponse update(Long memberId, Long calendarId, CalendarUpdateRequest request) {
        BookCalendar calendar = getOwnedCalendar(memberId, calendarId);
        if (request.readingDate() != null) {
            calendar.setReadingDate(request.readingDate());
        }
        if (request.pagesRead() != null) {
            calendar.setPagesRead(request.pagesRead());
        }
        if (request.readingMinutes() != null) {
            calendar.setReadingMinutes(request.readingMinutes());
        }
        if (request.memo() != null) {
            calendar.setMemo(request.memo());
        }
        bookCalendarRepository.flush(); // updatedAt이 응답에 반영되도록 먼저 UPDATE
        return CalendarResponse.from(calendar);
    }

    // 7.7 기록 삭제
    // shortcut: AI 이미지 파일 삭제는 D의 deleteImage(url)가 머지되면 여기서 호출
    @Transactional
    public void delete(Long memberId, Long calendarId) {
        bookCalendarRepository.delete(getOwnedCalendar(memberId, calendarId));
    }

    // 6.3 서재 상세의 독서 통계: B의 12번 API가 본인 서재인지 확인한 뒤 호출
    public ReadingStatsResponse getStats(Long userBookId) {
        return bookCalendarRepository.findStatsByUserBookId(userBookId);
    }

    // 6.4(B의 13번): 기록이 있는 책을 WANT_TO_READ로 되돌리면 422. 본인 서재인지 확인한 뒤 호출
    public boolean hasRecords(Long userBookId) {
        return bookCalendarRepository.existsByUserBook_Id(userBookId);
    }

    // 6.5(B의 14번): 서재 삭제 전에 받아 D의 deleteImage(url)로 파일을 지움. 기록 행은 DB CASCADE로 함께 삭제됨
    public List<String> findAiImageUrls(Long userBookId) {
        return bookCalendarRepository.findAiImageUrlsByUserBookId(userBookId);
    }

    // D(기록 이미지)가 재사용: 없으면 404, 다른 회원의 기록이면 403
    public BookCalendar getOwnedCalendar(Long memberId, Long calendarId) {
        BookCalendar calendar = bookCalendarRepository.findById(calendarId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "독서 기록을 찾을 수 없습니다."));
        checkOwner(calendar.getUserBook(), memberId);
        return calendar;
    }

    // shortcut: B의 getOwnedUserBook(memberId, userBookId)가 머지되면 그것으로 교체
    private UserBook getOwnedUserBook(Long memberId, Long userBookId) {
        UserBook userBook = userBookRepository.findById(userBookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "서재에 없는 책입니다."));
        checkOwner(userBook, memberId);
        return userBook;
    }

    private void checkOwner(UserBook userBook, Long memberId) {
        if (!userBook.getMember().getId().equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "다른 회원의 독서 기록에는 접근할 수 없습니다.");
        }
    }
}
