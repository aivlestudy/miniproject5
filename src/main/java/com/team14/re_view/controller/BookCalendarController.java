package com.team14.re_view.controller;

import com.team14.re_view.dto.CalendarCreateRequest;
import com.team14.re_view.dto.CalendarResponse;
import com.team14.re_view.dto.CalendarUpdateRequest;
import com.team14.re_view.service.BookCalendarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// shortcut: 인증(A) 머지 전이라 회원 ID를 X-Member-Id 헤더로 받음, 머지되면 @AuthenticationPrincipal Long memberId로 교체
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BookCalendarController {
    private static final String MEMBER_ID = "X-Member-Id";

    private final BookCalendarService bookCalendarService;

    @PostMapping("/user-books/{userBookId}/calendars")
    public ResponseEntity<CalendarResponse> create(@RequestHeader(MEMBER_ID) Long memberId,
                                                   @PathVariable Long userBookId,
                                                   @Valid @RequestBody CalendarCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookCalendarService.create(memberId, userBookId, request));
    }

    @GetMapping("/user-books/{userBookId}/calendars")
    public List<CalendarResponse> findByUserBook(@RequestHeader(MEMBER_ID) Long memberId,
                                                 @PathVariable Long userBookId) {
        return bookCalendarService.findByUserBook(memberId, userBookId);
    }

    @GetMapping("/calendars/{calendarId}")
    public CalendarResponse findById(@RequestHeader(MEMBER_ID) Long memberId,
                                     @PathVariable Long calendarId) {
        return bookCalendarService.findById(memberId, calendarId);
    }

    @PatchMapping("/calendars/{calendarId}")
    public CalendarResponse update(@RequestHeader(MEMBER_ID) Long memberId,
                                   @PathVariable Long calendarId,
                                   @Valid @RequestBody CalendarUpdateRequest request) {
        return bookCalendarService.update(memberId, calendarId, request);
    }

    // 명세 1.1: 삭제는 200 {} (프론트 request()가 본문을 JSON으로 읽음)
    @DeleteMapping("/calendars/{calendarId}")
    public Map<String, Object> delete(@RequestHeader(MEMBER_ID) Long memberId,
                                      @PathVariable Long calendarId) {
        bookCalendarService.delete(memberId, calendarId);
        return Map.of();
    }
}
