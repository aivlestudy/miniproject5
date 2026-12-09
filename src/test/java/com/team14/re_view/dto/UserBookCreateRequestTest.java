package com.team14.re_view.dto;

import com.team14.re_view.domain.Category;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class UserBookCreateRequestTest {
    Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    String content = "열 글자 넘는 감상문입니다.";

    boolean valid(Long bookId, UserBookCreateRequest.NewBook newBook) {
        return validator.validate(new UserBookCreateRequest(bookId, newBook, null, 4, content)).isEmpty();
    }

    UserBookCreateRequest.NewBook book(String title) {
        return new UserBookCreateRequest.NewBook(title, "헤르만 헤세", null, Category.소설);
    }

    @Test
    void bookId와_newBook은_정확히_하나만() {
        assertThat(valid(15L, null)).isTrue();
        assertThat(valid(null, book("데미안"))).isTrue();
        assertThat(valid(15L, book("데미안"))).isFalse();
        assertThat(valid(null, null)).isFalse();
    }

    @Test
    void 새_도서_제목은_공백_제외_1에서_100자() {
        assertThat(valid(null, book("가"))).isTrue();
        assertThat(valid(null, book("  가  "))).isTrue();
        assertThat(valid(null, book("가".repeat(100)))).isTrue();
        assertThat(valid(null, book("가".repeat(101)))).isFalse();
        assertThat(valid(null, book("   "))).isFalse();
        assertThat(valid(null, book(null))).isFalse();
        assertThat(valid(null, new UserBookCreateRequest.NewBook("데미안", "헤세", null, null))).isFalse();
    }

    @Test
    void 검증_실패_메시지는_화면에_보여_줄_한글() {
        var violations = validator.validate(new UserBookCreateRequest(15L, null, null, 6, null));

        assertThat(violations).extracting(v -> v.getPropertyPath().toString() + ": " + v.getMessage())
                .containsExactlyInAnyOrder("rating: 별점은 1~5점입니다.", "content: 내용은 필수입니다.");
    }

    @Test
    void 날짜는_오늘까지만_미래면_400() {
        LocalDate today = LocalDate.now();
        assertThat(validator.validate(new UserBookCreateRequest(15L, null, null, 4, content, today.minusDays(3), today))).isEmpty();
        assertThat(validator.validate(new UserBookCreateRequest(15L, null, null, 4, content, null, today.plusDays(1))))
                .extracting(v -> v.getPropertyPath().toString() + ": " + v.getMessage())
                .containsExactly("completedAt: 완독한 날은 오늘 이후일 수 없습니다.");
        assertThat(validator.validate(new UserBookUpdateRequest(null, null, null, null, today.plusDays(1), null)))
                .extracting(v -> v.getPropertyPath().toString() + ": " + v.getMessage())
                .containsExactly("startedAt: 읽기 시작한 날은 오늘 이후일 수 없습니다.");
    }
}
