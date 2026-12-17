package com.pawcare.dto;

import com.pawcare.entity.RescheduleLog;
import java.time.LocalDate;

/**
 * Public representation of a single reschedule log entry.
 */
public record RescheduleHistoryResponse(
    Long id,
    Long stayId,
    LocalDate oldCheckInDate,
    LocalDate newCheckInDate,
    int daysNotice,
    int fee,
    LocalDate performedDate) {

  public static RescheduleHistoryResponse from(RescheduleLog log) {
    return new RescheduleHistoryResponse(
        log.getId(),
        log.getStay().getId(),
        log.getOldCheckInDate(),
        log.getNewCheckInDate(),
        log.getDaysNotice(),
        log.getFee(),
        log.getPerformedDate());
  }
}
