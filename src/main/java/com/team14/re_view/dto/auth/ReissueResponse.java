package com.team14.re_view.dto.auth;

public record ReissueResponse(
        String tokenType,
        String accessToken,
        long accessTokenExpiresIn,
        String refreshToken
) {
}
