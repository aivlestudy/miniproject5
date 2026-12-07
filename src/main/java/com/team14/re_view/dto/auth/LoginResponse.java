package com.team14.re_view.dto.auth;

public record LoginResponse(
        Long memberId,
        String email,
        String tokenType,
        String accessToken,
        long accessTokenExpiresIn,
        String refreshToken
) {
}

