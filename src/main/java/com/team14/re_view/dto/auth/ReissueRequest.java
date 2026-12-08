package com.team14.re_view.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record ReissueRequest(
        @NotBlank(message = "refresh token은 필수입니다.") String refreshToken
) {
}
