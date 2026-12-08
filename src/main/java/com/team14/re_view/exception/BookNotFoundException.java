package com.team14.re_view.exception;

public class BookNotFoundException extends BusinessException {
    public BookNotFoundException() {
        super(ErrorCode.BOOK_NOT_FOUND);
    }
}
