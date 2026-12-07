package com.team14.re_view.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserBookUpdateRequestTest {
    boolean ok(String content) {
        return content.matches(UserBookUpdateRequest.CONTENT_RULE);
    }

    @Test
    void 내용은_앞뒤_공백을_뺀_길이가_10에서_1000자() {
        assertThat(ok("가나다라마바사아자차")).isTrue();            // 10자
        assertThat(ok("  가나다라마바사아자차\n")).isTrue();        // 앞뒤 공백은 세지 않음
        assertThat(ok("가 나 다 라 마")).isFalse();                 // 앞뒤 공백 빼고 9자
        assertThat(ok("가         ")).isFalse();                   // 글자 1개 + 공백 9개
        assertThat(ok("          ")).isFalse();
        assertThat(ok("줄\n바꿈도 들어간 감상문")).isTrue();
        assertThat(ok("가".repeat(1000))).isTrue();
        assertThat(ok("가".repeat(1001))).isFalse();
    }
}
