package com.team14.re_view.dto;

// ERD.md 4.6 다른 회원 프로필: 이메일 대신 가린 displayName만 공개
public record MemberProfileResponse(
        Long memberId,
        String displayName,
        ReadingSummaryResponse readingSummary
) {
    // @ 앞부분의 앞 3글자 + ***, 3글자 이하면 첫 글자 + *** (reader@x.com → rea***, abc@x.com → a***)
    public static String mask(String email) {
        String local = email.substring(0, email.indexOf('@'));
        return local.substring(0, local.length() > 3 ? 3 : 1) + "***";
    }
}
