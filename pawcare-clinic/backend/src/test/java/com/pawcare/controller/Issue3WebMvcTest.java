package com.pawcare.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.DailyRevenueResponse;
import com.pawcare.dto.KennelCapacityResponse;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.exception.GlobalExceptionHandler;
import com.pawcare.service.ReportService;
import com.pawcare.service.StayService;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {StayController.class, ReportController.class})
@Import({ClinicClock.class, GlobalExceptionHandler.class})
class Issue3WebMvcTest {
  @Autowired private MockMvc mockMvc;
  @MockBean private StayService stayService;
  @MockBean private ReportService reportService;

  @Test
  void completeStayAndDailyReportEndpointsReturnExpectedResponses() throws Exception {
    when(stayService.completeStay(eq(2L), any()))
        .thenReturn(
            new StayResponse(
                2L,
                "Bong",
                "Tran Quoc Bao",
                KennelType.SMALL,
                LocalDate.of(2026, 12, 24),
                3,
                600_000,
                StayStatus.COMPLETED,
                1,
                90_000,
                60_000,
                630_000));

    mockMvc
        .perform(
            patch("/api/stays/2/complete")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"loyaltyCode\":\"PAW10\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("COMPLETED"))
        .andExpect(jsonPath("$.discount").value(60000))
        .andExpect(jsonPath("$.finalAmount").value(630000));

    when(reportService.getDailyReport("2026-12-26"))
        .thenReturn(
            new DailyReportResponse(
                "2026-12-26",
                Map.of(
                    "SMALL", new KennelCapacityResponse(4, 4, 0),
                    "LARGE", new KennelCapacityResponse(4, 0, 4)),
                new DailyRevenueResponse(0, 0, 0, 0, 0)));

    mockMvc
        .perform(get("/api/reports/daily").param("date", "2026-12-26"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.capacity.SMALL.used").value(4))
        .andExpect(jsonPath("$.capacity.SMALL.available").value(0))
        .andExpect(jsonPath("$.capacity.LARGE.available").value(4))
        .andExpect(jsonPath("$.revenue.netRevenue").value(0));

    when(reportService.getDailyReport(null))
        .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "Ngày báo cáo không được để trống."));
    mockMvc
        .perform(get("/api/reports/daily"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isString());
  }
}
