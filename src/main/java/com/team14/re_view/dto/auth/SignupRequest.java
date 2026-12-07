package com.team14.re_view.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank
        @Email
        @Size(max = 100)
        String email,

        @NotBlank
        @Size(min = 8, max = 20)
        @Pattern(
                regexp = "(?=.*[A-Za-z])(?=.*[0-9]).*",
                message = "비밀번호에는 영문과 숫자가 각각 하나 이상 필요합니다."
        )
        String password
) {
}
