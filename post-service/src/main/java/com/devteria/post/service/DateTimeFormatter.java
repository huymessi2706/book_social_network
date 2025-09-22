package com.devteria.post.service;

import org.springframework.stereotype.Component;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

@Component
public class DateTimeFormatter {

    Map<Long, Function<Instant, String>> formatters;

    public DateTimeFormatter() {
        formatters = new LinkedHashMap<>();
        formatters.put(60L, this::formatInSeconds);
        formatters.put(3600L, this::formatInMinutes);
        formatters.put(86400L, this::formatInHours);
        formatters.put(Long.MAX_VALUE, this::formatInDate);
    }

    public String format(Instant instant) {
        var elapseSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        var strategy = formatters.entrySet().stream().filter(elapse -> elapseSeconds < elapse.getKey())
                .findFirst().get();

        return strategy.getValue().apply(instant);
    }

    private String formatInSeconds(Instant instant) {
        var elapseSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        return elapseSeconds + " seconds";
    }

    private String formatInMinutes(Instant instant) {
        var elapseMinutes = ChronoUnit.MINUTES.between(instant, Instant.now());
        return elapseMinutes + " minutes";
    }

    private String formatInHours(Instant instant) {
        var elapseHours = ChronoUnit.HOURS.between(instant, Instant.now());
        return elapseHours + " hours";
    }

    private String formatInDate(Instant instant) {
        LocalDateTime localDateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ISO_DATE;

        return localDateTime.format(formatter);
    }
}
