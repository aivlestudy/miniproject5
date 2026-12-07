package com.team14.re_view.controller;

import com.team14.re_view.dto.UserBookCreateRequest;
import com.team14.re_view.dto.UserBookResponse;
import com.team14.re_view.dto.UserBookUpdateRequest;
import com.team14.re_view.service.UserBookService;
import jakarta.validation.Valid;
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

    @GetMapping("/{userBookId}")
    public UserBookResponse getOne(@AuthenticationPrincipal Long memberId,
                                   @PathVariable Long userBookId) {
        return userBookService.findById(memberId, userBookId);
    }

    @PatchMapping("/{userBookId}")
    public UserBookResponse update(@AuthenticationPrincipal Long memberId,
                                   @PathVariable Long userBookId,
                                   @Valid @RequestBody UserBookUpdateRequest request) {
        return userBookService.update(memberId, userBookId, request);
    }

    // 명세: 삭제 응답은 204가 아니라 200 {}
    @DeleteMapping("/{userBookId}")
    public Map<String, Object> delete(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long userBookId) {
        userBookService.delete(memberId, userBookId);
        return Map.of();
    }
}
