package com.team14.re_view.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// 명세 1.1 실패 응답. fields는 400 검증 실패일 때만 나감
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        int status,
        String code,
        String message,
        List<FieldError> fields
) {
    public record FieldError(String field, String reason) {
    }

    public static ErrorResponse of(int status, String code, String message) {
        return new ErrorResponse(status, code, message, null);
    }
}
