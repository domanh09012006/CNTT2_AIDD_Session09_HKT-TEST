package com.pawcare.entity;

/**
 * Supported kennel types with nightly rate in VND and daily capacity limit.
 */
public enum KennelType {
  SMALL(200_000),
  LARGE(250_000);

  public static final int MAX_CAPACITY_PER_DAY = 4;

  private final int pricePerNight;

  KennelType(int pricePerNight) {
    this.pricePerNight = pricePerNight;
  }

  public int getPricePerNight() {
    return pricePerNight;
  }
}
