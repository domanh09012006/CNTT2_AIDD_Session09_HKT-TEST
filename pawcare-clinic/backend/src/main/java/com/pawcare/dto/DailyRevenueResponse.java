package com.pawcare.dto;

/**
 * Aggregated revenue metrics for COMPLETED stays on a report date.
 */
public record DailyRevenueResponse(
    int completedCount, long grossRevenue, long totalFee, long totalDiscount, long netRevenue) {}
