package com.team14.re_view.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 100, message = "이메일은 100자까지 입력할 수 있습니다.")
        String email,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(min = 8, max = 20, message = "비밀번호는 8~20자입니다.")
        @Pattern(
                regexp = "(?=.*[A-Za-z])(?=.*[0-9]).*",
                message = "비밀번호에는 영문과 숫자가 각각 하나 이상 필요합니다."
        )
        String password
) {
}
