package com.pawcare.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pawcare.exception.ApiException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DateValidatorTest {
  @Test
  void parseStrictDateAcceptsValidCalendarDates() {
    assertEquals(LocalDate.of(2026, 12, 20), DateValidator.parseStrictDate("2026-12-20", "Ngày"));
    assertEquals(
        LocalDate.of(2028, 2, 29), DateValidator.parseStrictDate(" 2028-02-29 ", "Ngày"));
  }

  @Test
  void parseStrictDateRejectsNonExistentCalendarDates() {
    ApiException feb31 =
        assertThrows(
            ApiException.class, () -> DateValidator.parseStrictDate("2026-02-31", "Ngày"));
    assertEquals(HttpStatus.BAD_REQUEST, feb31.getStatus());

    ApiException nonLeapFeb29 =
        assertThrows(
            ApiException.class, () -> DateValidator.parseStrictDate("2026-02-29", "Ngày"));
    assertEquals(HttpStatus.BAD_REQUEST, nonLeapFeb29.getStatus());
  }

  @Test
  void parseStrictDateRejectsInvalidFormatsAndBlanks() {
    assertThrows(ApiException.class, () -> DateValidator.parseStrictDate(null, "Ngày"));
    assertThrows(ApiException.class, () -> DateValidator.parseStrictDate("   ", "Ngày"));
    assertThrows(ApiException.class, () -> DateValidator.parseStrictDate("20-12-2026", "Ngày"));
    assertThrows(ApiException.class, () -> DateValidator.parseStrictDate("2026/12/20", "Ngày"));
  }
}
