package com.team14.re_view.dto;

// ERD.md 4.4 내 정보
public record MyInfoResponse(
        Long memberId,
        String email,
        ReadingSummaryResponse readingSummary
) {
}
