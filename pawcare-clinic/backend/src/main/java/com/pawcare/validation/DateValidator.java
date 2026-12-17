package com.pawcare.validation;

import com.pawcare.exception.ApiException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/**
 * Strict calendar date parser for YYYY-MM-DD strings.
 */
public final class DateValidator {
  private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
  private static final DateTimeFormatter STRICT_ISO_FORMATTER =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private DateValidator() {}

  public static LocalDate parseStrictDate(String rawDate, String fieldLabel) {
    if (rawDate == null || rawDate.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldLabel + " không được để trống.");
    }
    String normalized = rawDate.trim();
    if (!ISO_DATE_PATTERN.matcher(normalized).matches()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, fieldLabel + " phải đúng định dạng YYYY-MM-DD.");
    }
    try {
      return LocalDate.parse(normalized, STRICT_ISO_FORMATTER);
    } catch (DateTimeParseException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, fieldLabel + " không phải là ngày hợp lệ trên lịch.");
    }
  }
}
