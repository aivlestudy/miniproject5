package com.team14.re_view.dto;

import com.team14.re_view.domain.Category;
import com.team14.re_view.domain.ReadingStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// 6.1: 기존 도서는 bookId, 검색에 없는 책은 newBook. 정확히 하나만
public record UserBookCreateRequest(
        Long bookId,

        @Valid
        NewBook newBook,

        // 비우면 COMPLETED (6.1)
        ReadingStatus readingStatus,

        @NotNull(message = "별점은 필수입니다.")
        @Min(value = 1, message = "별점은 1~5점입니다.")
        @Max(value = 5, message = "별점은 1~5점입니다.")
        Integer rating,

        @NotNull(message = "내용은 필수입니다.")
        @Pattern(regexp = UserBookUpdateRequest.CONTENT_RULE, message = "내용은 공백 제외 10~1000자로 입력하세요.")
        String content
) {
    @AssertTrue(message = "bookId와 newBook 중 하나만 보내세요.")
    public boolean isOneBookGiven() {
        return (bookId == null) != (newBook == null);
    }

    // 1.3 도서 필드. isbn 형식은 서비스에서 Book.normalizeIsbn으로 검사
    public record NewBook(
            @NotNull(message = "제목은 필수입니다.")
            @Pattern(regexp = NAME_RULE, message = "제목은 공백 제외 1~100자로 입력하세요.")
            String title,

            @NotNull(message = "저자는 필수입니다.")
            @Pattern(regexp = NAME_RULE, message = "저자는 공백 제외 1~100자로 입력하세요.")
            String author,

            String isbn,

            @NotNull(message = "카테고리는 필수입니다.")
            Category category
    ) {
        // 앞뒤 공백을 뺀 길이가 1~100자
        static final String NAME_RULE = "(?s)\\s*\\S(.{0,98}\\S)?\\s*";
    }
}
