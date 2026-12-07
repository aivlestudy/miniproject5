package com.team14.re_view.dto;

import com.team14.re_view.domain.ReadingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 보낸 필드만 바꾸므로 모두 선택 (null이면 그대로 둠)
public record UserBookUpdateRequest(
        ReadingStatus readingStatus,

        @Min(1)
        @Max(5)
        Integer rating,

        @Size(min = 10, max = 1000)
        @Pattern(regexp = ".*\\S.*", message = "내용을 입력하세요.")
        String content
) {
}
