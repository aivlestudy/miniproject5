package com.team14.re_view.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class WebConfigTest {
    @Test
    void Instant는_밀리초_3자리_UTC로_나간다() {
        JsonMapper.Builder builder = JsonMapper.builder();
        new WebConfig().instantAsIsoMillis().customize(builder);
        JsonMapper mapper = builder.build();

        assertThat(mapper.writeValueAsString(Instant.parse("2026-12-04T06:17:00Z")))
                .isEqualTo("\"2026-12-04T06:17:00.000Z\"");
        assertThat(mapper.writeValueAsString(Instant.parse("2026-12-08T00:23:00.765973Z")))
                .isEqualTo("\"2026-12-08T00:23:00.765Z\"");
    }
}
