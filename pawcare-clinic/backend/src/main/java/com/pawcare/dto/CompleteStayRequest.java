package com.pawcare.dto;

/**
 * Optional request payload for completing a stay with a loyalty discount code.
 */
public class CompleteStayRequest {
  private String loyaltyCode;

  public CompleteStayRequest() {}

  public CompleteStayRequest(String loyaltyCode) {
    this.loyaltyCode = loyaltyCode;
  }

  public String getLoyaltyCode() {
    return loyaltyCode;
  }

  public void setLoyaltyCode(String loyaltyCode) {
    this.loyaltyCode = loyaltyCode;
  }
}
