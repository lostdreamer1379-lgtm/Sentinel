package com.sentinel.backend.analytics;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnalyticsWindowTest {

    @Test
    void parsesOnlySupportedBoundedWindows() {
        assertThat(AnalyticsWindow.parse("24H")).isEqualTo(AnalyticsWindow.DAY);
        assertThat(AnalyticsWindow.parse("7d")).isEqualTo(AnalyticsWindow.WEEK);
        assertThat(AnalyticsWindow.parse("30d")).isEqualTo(AnalyticsWindow.MONTH);
        assertThatThrownBy(() -> AnalyticsWindow.parse("all"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("24h, 7d, or 30d");
    }
}
