package com.team14.re_view.service;

import com.team14.re_view.domain.BookCalendar;
import com.team14.re_view.domain.ReadingStatus;
import com.team14.re_view.domain.UserBook;
import com.team14.re_view.dto.CalendarCreateRequest;
import com.team14.re_view.dto.CalendarResponse;
import com.team14.re_view.dto.CalendarUpdateRequest;
import com.team14.re_view.dto.MonthlyCalendarResponse;
import com.team14.re_view.exception.BusinessException;
import com.team14.re_view.exception.ErrorCode;
import com.team14.re_view.repository.BookCalendarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookCalendarService {
    private final BookCalendarRepository bookCalendarRepository;
    private final UserBookService userBookService;

    // 7.1 기록 작성
    @Transactional
    public CalendarResponse create(Long memberId, Long userBookId, CalendarCreateRequest request) {
        UserBook userBook = userBookService.getOwnedUserBook(memberId, userBookId);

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
        userBookService.getOwnedUserBook(memberId, userBookId);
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

    // D(기록 이미지)가 재사용: 없으면 404, 다른 회원의 기록이면 403
    public BookCalendar getOwnedCalendar(Long memberId, Long calendarId) {
        BookCalendar calendar = bookCalendarRepository.findById(calendarId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CALENDAR_NOT_FOUND));
        checkOwner(calendar.getUserBook(), memberId);
        return calendar;
    }

    private void checkOwner(UserBook userBook, Long memberId) {
        if (!userBook.getMember().getId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "다른 회원의 독서 기록에는 접근할 수 없습니다.");
        }
    }
}
