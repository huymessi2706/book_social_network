package com.devteria.post.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

class DateTimeFormatterTest {
    private final DateTimeFormatter formatter = new DateTimeFormatter();

    @Test
    void format_underOneMinute_showsSeconds() {
        String result = formatter.format(Instant.now().minus(30, ChronoUnit.SECONDS));

        assertThat(result).endsWith(" seconds");
    }

    @Test
    void format_underOneHour_showsMinutes() {
        assertThat(formatter.format(Instant.now().minus(5, ChronoUnit.MINUTES))).isEqualTo("5 minutes");
    }

    @Test
    void format_underOneDay_showsHours() {
        assertThat(formatter.format(Instant.now().minus(3, ChronoUnit.HOURS))).isEqualTo("3 hours");
    }

    @Test
    void format_olderThanOneDay_showsIsoDate() {
        Instant twoDaysAgo = Instant.now().minus(2, ChronoUnit.DAYS);

        String expected = LocalDate.ofInstant(twoDaysAgo, ZoneId.systemDefault()).toString();

        assertThat(formatter.format(twoDaysAgo)).isEqualTo(expected);
    }

    @Test
    void format_justBelowMinuteBoundary_stillSeconds() {
        assertThat(formatter.format(Instant.now().minus(59, ChronoUnit.SECONDS))).endsWith(" seconds");
    }
}
