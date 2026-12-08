package com.team14.re_view.dto;

import com.team14.re_view.config.WebConfig;
import com.team14.re_view.domain.AiImageStatus;
import com.team14.re_view.domain.Category;
import com.team14.re_view.domain.ReadingStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PublicUserBookResponseTest {
    @Test
    void 항목은_작성자와_UserBook_필드가_한_단계로_나간다() {
        JsonMapper.Builder builder = JsonMapper.builder();
        new WebConfig().instantAsIsoMillis().customize(builder);
        Instant t = Instant.parse("2026-12-04T06:17:00Z");
        UserBookResponse ub = new UserBookResponse(101L, 4L, null, "데미안", "헤르만 헤세", Category.소설,
                ReadingStatus.COMPLETED, LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 4), 4, "열 글자 넘는 감상문입니다.",
                null, AiImageStatus.NOT_GENERATED, t, t, null);
        var res = new PublicUserBookResponse(List.of(new PublicUserBookResponse.Item(3L, "rea***", ub)), 0, 20, 1, 1, false);

        JsonNode item = builder.build().valueToTree(res).get("content").get(0);

        assertThat(item.get("memberId").asLong()).isEqualTo(3L);
        assertThat(item.get("displayName").asString()).isEqualTo("rea***");
        assertThat(item.get("userBookId").asLong()).isEqualTo(101L);
        assertThat(item.get("createdAt").asString()).isEqualTo("2026-12-04T06:17:00.000Z");
        assertThat(item.has("userBook")).isFalse();
        assertThat(item.has("stats")).isFalse();
    }
}
