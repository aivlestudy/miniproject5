package com.team14.re_view.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BookTest {

    @Test
    void normalizeIsbn() {
        assertEquals("9780306406157", Book.normalizeIsbn("978-0-306-40615-7"));
        assertEquals("9780306406157", Book.normalizeIsbn("0 306 40615 2"));   // ISBN-10 → 13
        assertEquals("9780804429573", Book.normalizeIsbn("080442957x"));     // 체크 문자 X
        assertNull(Book.normalizeIsbn("9780306406158"));                     // 체크섬 틀림
        assertNull(Book.normalizeIsbn("0306406153"));
        assertNull(Book.normalizeIsbn("1234567890123"));                     // 978/979 아님
        assertNull(Book.normalizeIsbn("abc"));
    }
}
