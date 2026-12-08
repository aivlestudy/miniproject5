package com.team14.re_view.exception;

import lombok.Getter;

// 서비스 예외의 공통 부모. 전역 핸들러가 errorCode의 status·name()과 getMessage()로 {status, code, message}를 만든다.
@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage());
    }

    // 같은 코드라도 화면에 보여 줄 문구를 바꿀 때
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
