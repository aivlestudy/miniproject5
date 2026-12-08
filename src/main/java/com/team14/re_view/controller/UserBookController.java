package com.team14.re_view.controller;

import com.team14.re_view.dto.PublicUserBookResponse;
import com.team14.re_view.dto.UserBookCreateRequest;
import com.team14.re_view.dto.UserBookResponse;
import com.team14.re_view.dto.UserBookUpdateRequest;
import com.team14.re_view.service.UserBookService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/user-books")
public class UserBookController {
    private final UserBookService userBookService;

    @PostMapping
    public ResponseEntity<UserBookResponse> create(@AuthenticationPrincipal Long memberId,
                                                   @Valid @RequestBody UserBookCreateRequest request) {
        UserBookResponse saved = userBookService.create(memberId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public List<UserBookResponse> getAll(@AuthenticationPrincipal Long memberId) {
        return userBookService.findAll(memberId);
    }

    // 4.8 공개 서재(홈). "/public"은 "/{userBookId}"보다 먼저 매칭됨
    @GetMapping("/public")
    public PublicUserBookResponse getPublic(@RequestParam(defaultValue = "0") @Min(value = 0, message = "page는 0 이상이어야 합니다.") int page,
                                            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size는 1~100 사이여야 합니다.") @Max(value = 100, message = "size는 1~100 사이여야 합니다.") int size) {
        return userBookService.findPublic(page, size);
    }

    @GetMapping("/{userBookId}")
    public UserBookResponse getOne(@AuthenticationPrincipal Long memberId,
                                   @PathVariable Long userBookId) {
        return userBookService.findById(memberId, userBookId);
    }

    // 6.4 서재 수정 · 6.6 표지 저장: PATCH 본문을 받아 로그인한 회원의 서재 항목을 수정한다.
    @PatchMapping("/{userBookId}")
    public UserBookResponse update(@AuthenticationPrincipal Long memberId,
                                   @PathVariable Long userBookId,
                                   @Valid @RequestBody UserBookUpdateRequest request) {
        return userBookService.update(memberId, userBookId, request);
    }

    // 6.5 서재에서 삭제: 처리 후 200 {}를 반환한다.
    @DeleteMapping("/{userBookId}")
    public Map<String, Object> delete(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long userBookId) {
        userBookService.delete(memberId, userBookId);
        return Map.of();
    }
}
