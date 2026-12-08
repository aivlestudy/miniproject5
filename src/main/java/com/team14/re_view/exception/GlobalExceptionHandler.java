package com.team14.re_view.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

// 모든 Controller의 예외를 명세 1.1 형식 { status, code, message, fields }로 응답
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 도서 없음 -> 404 (교안 미션 6 힌트의 전용 핸들러)
    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleBookNotFound(BookNotFoundException e) {
        return toResponse(e);
    }

    // 그 밖의 서비스 예외 (미션 5): ErrorCode의 상태·이름과 예외 메시지. 없으면 404·403·409·422가 전부 500이 됨
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        return toResponse(e);
    }

    // @Valid 검증 실패 (요청 본문) -> 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        List<ErrorResponse.FieldError> fields = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorResponse.FieldError(error.getField(), error.getDefaultMessage()))
                .toList();
        String message = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return badRequest(new ErrorResponse(400, ErrorCode.INVALID_INPUT.name(), message, fields));
    }

    // @RequestParam의 @Min·@Max 등 검증 실패 -> 400
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParamValidation(HandlerMethodValidationException e) {
        String message = e.getAllErrors().get(0).getDefaultMessage();
        return badRequest(ErrorResponse.of(400, ErrorCode.INVALID_INPUT.name(), message));
    }

    // JSON 문법 오류, 없는 enum 값, 숫자 자리에 글자, 필수 쿼리 파라미터 누락, JSON이 아닌 Content-Type -> 400
    @ExceptionHandler({HttpMessageNotReadableException.class,
            HttpMediaTypeNotSupportedException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
        log.warn("잘못된 요청 형식: {}", e.getMessage());
        return badRequest(ErrorResponse.of(400, ErrorCode.INVALID_INPUT.name(), ErrorCode.INVALID_INPUT.getMessage()));
    }

    // 없는 주소 -> 404
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(404)
                .body(ErrorResponse.of(404, "NOT_FOUND", "요청한 주소를 찾을 수 없습니다."));
    }

    // 주소는 있지만 지원하지 않는 메서드 -> 405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(405)
                .body(ErrorResponse.of(405, "METHOD_NOT_ALLOWED", "지원하지 않는 요청 방식입니다."));
    }

    // 그 밖의 예상 못 한 오류 -> 500 (원인은 서버 로그에만 남김)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
        log.error("처리하지 못한 예외", e);
        ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
        return ResponseEntity.status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode.getStatus().value(), errorCode.name(), errorCode.getMessage()));
    }

    private static ResponseEntity<ErrorResponse> toResponse(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        return ResponseEntity.status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode.getStatus().value(), errorCode.name(), e.getMessage()));
    }

    private static ResponseEntity<ErrorResponse> badRequest(ErrorResponse body) {
        return ResponseEntity.badRequest().body(body);
    }
}
