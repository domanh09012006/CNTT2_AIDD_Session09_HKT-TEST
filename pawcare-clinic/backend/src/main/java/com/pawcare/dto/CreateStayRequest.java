package com.pawcare.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Request payload for creating a boarding stay.
 */
public class CreateStayRequest {
  private String petName;
  private String ownerName;

  @JsonAlias("cageType")
  private String kennelType;

  private String checkInDate;
  private Integer nights;

  public CreateStayRequest() {}

  public CreateStayRequest(
      String petName, String ownerName, String kennelType, String checkInDate, Integer nights) {
    this.petName = petName;
    this.ownerName = ownerName;
    this.kennelType = kennelType;
    this.checkInDate = checkInDate;
    this.nights = nights;
  }

  public String getPetName() {
    return petName;
  }

  public void setPetName(String petName) {
    this.petName = petName;
  }

  public String getOwnerName() {
    return ownerName;
  }

  public void setOwnerName(String ownerName) {
    this.ownerName = ownerName;
  }

  public String getKennelType() {
    return kennelType;
  }

  public void setKennelType(String kennelType) {
    this.kennelType = kennelType;
  }

  public String getCheckInDate() {
    return checkInDate;
  }

  public void setCheckInDate(String checkInDate) {
    this.checkInDate = checkInDate;
  }

  public Integer getNights() {
    return nights;
  }

  public void setNights(Integer nights) {
    this.nights = nights;
  }
}
