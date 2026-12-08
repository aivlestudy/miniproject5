package com.team14.re_view.dto;

import com.team14.re_view.domain.ReadingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

// 보낸 필드만 바꾸므로 모두 선택 (null이면 그대로 둠)
public record UserBookUpdateRequest(
        ReadingStatus readingStatus,

        @Min(value = 1, message = "별점은 1~5점입니다.")
        @Max(value = 5, message = "별점은 1~5점입니다.")
        Integer rating,

        @Pattern(regexp = CONTENT_RULE, message = "내용은 공백 제외 10~1000자로 입력하세요.")
        String content
) {
    // 1.3 content: 앞뒤 공백을 뺀 길이가 10~1000자 (첫 글자·끝 글자가 공백이 아니고 그 사이 8~998자)
    static final String CONTENT_RULE = "(?s)\\s*\\S.{8,998}\\S\\s*";
}
