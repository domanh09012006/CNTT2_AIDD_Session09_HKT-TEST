package com.pawcare.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.RescheduleHistoryResponse;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.GlobalExceptionHandler;
import com.pawcare.service.StayService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = StayController.class)
@Import({ClinicClock.class, GlobalExceptionHandler.class})
class StayControllerIssue2WebMvcTest {
  @Autowired private MockMvc mockMvc;
  @MockBean private StayService stayService;

  @Test
  void rescheduleAndHistoryEndpointsReturnExpectedJson() throws Exception {
    StayResponse stay =
        new StayResponse(
            2L,
            "Bong",
            "Tran Quoc Bao",
            KennelType.SMALL,
            LocalDate.of(2026, 12, 24),
            3,
            600_000,
            StayStatus.BOOKED,
            1,
            90_000,
            0,
            null);
    RescheduleHistoryResponse log =
        new RescheduleHistoryResponse(
            1L,
            2L,
            LocalDate.of(2026, 12, 22),
            LocalDate.of(2026, 12, 24),
            2,
            90_000,
            LocalDate.of(2026, 12, 20));
    when(stayService.rescheduleStay(eq(2L), any()))
        .thenReturn(new RescheduleResponse(stay, 90_000, List.of(log)));
    when(stayService.getRescheduleHistory(2L)).thenReturn(List.of(log));

    mockMvc
        .perform(
            patch("/api/stays/2/reschedule")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newCheckInDate\":\"2026-12-24\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fee").value(90000))
        .andExpect(jsonPath("$.stay.rescheduleCount").value(1))
        .andExpect(jsonPath("$.history[0].daysNotice").value(2));

    mockMvc
        .perform(get("/api/stays/2/history"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].fee").value(90000));
  }
}
