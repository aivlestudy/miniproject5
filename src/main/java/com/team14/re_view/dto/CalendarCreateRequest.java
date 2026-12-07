package com.team14.re_view.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// ERD.md 7.1 입력 규칙
public record CalendarCreateRequest(
        @NotNull(message = "읽은 날짜는 필수입니다.")
        @PastOrPresent(message = "미래 날짜는 기록할 수 없습니다.")
        LocalDate readingDate,

        @NotNull(message = "읽은 쪽수는 필수입니다.")
        @Min(value = 1, message = "읽은 쪽수는 1 이상이어야 합니다.")
        Integer pagesRead,

        @Min(value = 0, message = "독서 시간은 0~1440분입니다.")
        @Max(value = 1440, message = "독서 시간은 0~1440분입니다.")
        Integer readingMinutes,

        @Size(max = 1000, message = "메모는 1,000자까지 쓸 수 있습니다.")
        String memo
) {
}
