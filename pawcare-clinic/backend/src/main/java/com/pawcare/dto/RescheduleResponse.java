package com.pawcare.dto;

import java.util.List;

/**
 * Response payload returned after a successful stay reschedule.
 */
public record RescheduleResponse(
    StayResponse stay, int fee, List<RescheduleHistoryResponse> history) {}
