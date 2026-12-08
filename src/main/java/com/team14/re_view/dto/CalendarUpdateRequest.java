package com.team14.re_view.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// ERD.md 7.6: 보낸 필드(null이 아닌 값)만 바꾸고, 규칙은 7.1과 같음
public record CalendarUpdateRequest(
        @PastOrPresent(message = "미래 날짜는 기록할 수 없습니다.")
        LocalDate readingDate,

        @Min(value = 1, message = "읽은 쪽수는 1 이상이어야 합니다.")
        Integer pagesRead,

        @Min(value = 0, message = "독서 시간은 0~1440분입니다.")
        @Max(value = 1440, message = "독서 시간은 0~1440분입니다.")
        Integer readingMinutes,

        @Size(max = 1000, message = "메모는 1,000자까지 쓸 수 있습니다.")
        String memo,

        // 7.8 기록 이미지 저장: Vite 서버가 만든 PNG Data URL (data:image/png;base64,...)
        String aiImageUrl
) {
}
