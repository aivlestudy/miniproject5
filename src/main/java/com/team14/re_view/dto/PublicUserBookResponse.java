package com.team14.re_view.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.team14.re_view.domain.BookReview;
import com.team14.re_view.domain.UserBook;
import org.springframework.data.domain.Page;

import java.util.List;

// ERD.md 4.8 공개 서재 (페이지 응답). 항목은 작성자 + UserBook(6.0) 필드를 평평하게
public record PublicUserBookResponse(List<Item> content, int page, int size, long totalElements, int totalPages,
                                     boolean hasNext) {

    public record Item(Long memberId, String displayName, @JsonUnwrapped UserBookResponse userBook) {
    }

    public static PublicUserBookResponse from(Page<BookReview> page) {
        List<Item> content = page.getContent().stream()
                .map(review -> {
                    UserBook userBook = review.getUserBook();
                    return new Item(userBook.getMember().getId(),
                            MemberProfileResponse.mask(userBook.getMember().getEmail()),
                            UserBookResponse.from(userBook, review));
                })
                .toList();
        return new PublicUserBookResponse(content, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.hasNext());
    }
}
