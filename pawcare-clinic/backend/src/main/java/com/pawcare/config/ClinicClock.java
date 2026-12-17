package com.pawcare.config;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Provides the configured system business date (PAWCARE_TODAY) instead of wall-clock time.
 */
@Component
public class ClinicClock {
  private static final DateTimeFormatter STRICT_ISO =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private final LocalDate today;

  public ClinicClock(@Value("${pawcare.today:2026-12-20}") String configuredToday) {
    if (configuredToday == null || configuredToday.isBlank()) {
      this.today = LocalDate.of(2026, 12, 20);
    } else {
      try {
        this.today = LocalDate.parse(configuredToday.trim(), STRICT_ISO);
      } catch (DateTimeParseException ex) {
        throw new IllegalStateException("Invalid PAWCARE_TODAY configuration: " + configuredToday, ex);
      }
    }
  }

  public LocalDate today() {
    return today;
  }

  public String todayIso() {
    return today.format(STRICT_ISO);
  }
}
