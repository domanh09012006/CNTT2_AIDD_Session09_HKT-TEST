package com.pawcare.dto;

import java.util.Map;

/**
 * Daily capacity and revenue report response.
 */
public record DailyReportResponse(
    String date, Map<String, KennelCapacityResponse> capacity, DailyRevenueResponse revenue) {}
