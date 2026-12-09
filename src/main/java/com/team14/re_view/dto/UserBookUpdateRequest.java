package com.team14.re_view.dto;

import com.team14.re_view.domain.ReadingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

// 6.4 서재 수정: 값이 있는 필드만 변경한다.
public record UserBookUpdateRequest(
        ReadingStatus readingStatus,

        @Min(value = 1, message = "별점은 1~5점입니다.")
        @Max(value = 5, message = "별점은 1~5점입니다.")
        Integer rating,

        @Pattern(regexp = CONTENT_RULE, message = "내용은 공백 제외 10~1000자로 입력하세요.")
        String content,

        // 6.6 표지 저장 요청: 프론트가 보낸 PNG Data URL (data:image/png;base64,...).
        String coverImageUrl,

        // 6.4 날짜: 보내면 그 날짜로, 비우면 날짜 규칙대로 (서비스에서 상태와 순서 검사)
        @PastOrPresent(message = "읽기 시작한 날은 오늘 이후일 수 없습니다.")
        LocalDate startedAt,

        @PastOrPresent(message = "완독한 날은 오늘 이후일 수 없습니다.")
        LocalDate completedAt
) {
    // 날짜 없이 만드는 기존 호출용
    public UserBookUpdateRequest(ReadingStatus readingStatus, Integer rating, String content, String coverImageUrl) {
        this(readingStatus, rating, content, coverImageUrl, null, null);
    }

    // 1.3 content: 앞뒤 공백을 뺀 길이가 10~1000자 (첫 글자·끝 글자가 공백이 아니고 그 사이 8~998자)
    static final String CONTENT_RULE = "(?s)\\s*\\S.{8,998}\\S\\s*";
}
