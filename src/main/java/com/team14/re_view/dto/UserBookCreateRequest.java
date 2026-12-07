package com.team14.re_view.dto;

import com.team14.re_view.domain.ReadingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserBookCreateRequest(
        @NotNull
        Long bookId,

        // 비우면 COMPLETED (6.1)
        ReadingStatus readingStatus,

        @NotNull
        @Min(1)
        @Max(5)
        Integer rating,

        @NotNull
        @Pattern(regexp = UserBookUpdateRequest.CONTENT_RULE, message = "내용은 공백 제외 10~1000자로 입력하세요.")
        String content
) {
}
