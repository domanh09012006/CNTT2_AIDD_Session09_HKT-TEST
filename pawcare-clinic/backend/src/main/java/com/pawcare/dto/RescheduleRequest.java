package com.pawcare.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Request payload for rescheduling a stay's check-in date.
 */
public class RescheduleRequest {
  @JsonAlias({"newDate", "checkInDate"})
  private String newCheckInDate;

  public RescheduleRequest() {}

  public RescheduleRequest(String newCheckInDate) {
    this.newCheckInDate = newCheckInDate;
  }

  public String getNewCheckInDate() {
    return newCheckInDate;
  }

  public void setNewCheckInDate(String newCheckInDate) {
    this.newCheckInDate = newCheckInDate;
  }
}
