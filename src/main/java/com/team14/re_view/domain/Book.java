package com.team14.re_view.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

// 공통 도서: 최초 등록 후 수정·삭제하지 않음 (@Immutable이면 Hibernate가 UPDATE를 보내지 않음)
@Entity
@Immutable
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "book_id")
    private Long id;

    @Column(unique = true, length = 13)
    private String isbn;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 200)
    private String author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 100)
    private Category category;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 1.3·5.1: 하이픈·공백 제거 → ISBN-10/13 체크섬 검사 → ISBN-13으로 반환. 형식·체크섬이 틀리면 null
    public static String normalizeIsbn(String raw) {
        String s = raw.replaceAll("[-\\s]", "").toUpperCase();
        if (s.matches("\\d{9}[\\dX]")) {
            int sum = 0;
            for (int i = 0; i < 10; i++) {
                char c = s.charAt(i);
                sum += (10 - i) * (c == 'X' ? 10 : c - '0');
            }
            if (sum % 11 != 0) return null;
            s = "978" + s.substring(0, 9);
            return s + isbn13CheckDigit(s);
        }
        if (s.matches("97[89]\\d{10}") && isbn13CheckDigit(s.substring(0, 12)) == s.charAt(12) - '0') return s;
        return null;
    }

    private static int isbn13CheckDigit(String first12) {
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += (first12.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        return (10 - sum % 10) % 10;
    }
}
