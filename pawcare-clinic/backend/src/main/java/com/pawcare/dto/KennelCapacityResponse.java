package com.pawcare.dto;

/**
 * Daily kennel capacity breakdown for one kennel type.
 */
public record KennelCapacityResponse(int total, int used, int available) {}
