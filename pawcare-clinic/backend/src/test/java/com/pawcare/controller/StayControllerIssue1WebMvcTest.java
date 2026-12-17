package com.pawcare.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.exception.GlobalExceptionHandler;
import com.pawcare.service.StayService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {HealthController.class, StayController.class})
@Import({ClinicClock.class, GlobalExceptionHandler.class})
class StayControllerIssue1WebMvcTest {
  @Autowired private MockMvc mockMvc;
  @MockBean private StayService stayService;

  @Test
  void healthEndpointReturnsConfiguredToday() throws Exception {
    mockMvc
        .perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ok").value(true))
        .andExpect(jsonPath("$.today").value("2026-12-20"));
  }

  @Test
  void createStayRejectsDecimalNightsWith400JsonError() throws Exception {
    mockMvc
        .perform(
            post("/api/stays")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "petName": "Milo",
                      "ownerName": "An",
                      "kennelType": "SMALL",
                      "checkInDate": "2026-12-21",
                      "nights": 1.5
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isString());
  }

  @Test
  void listAndCancelPropagateExpectedStatusesAndPayloads() throws Exception {
    when(stayService.listStays(" milo ", null))
        .thenReturn(
            List.of(
                new StayResponse(
                    1L,
                    "Milo",
                    "Nguyen Minh Anh",
                    KennelType.SMALL,
                    LocalDate.of(2026, 12, 25),
                    2,
                    400_000,
                    StayStatus.BOOKED,
                    0,
                    0,
                    0,
                    null)));

    mockMvc
        .perform(get("/api/stays").param("petName", " milo "))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].petName").value("Milo"));

    when(stayService.listStays(null, "INVALID"))
        .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ."));
    mockMvc
        .perform(get("/api/stays").param("status", "INVALID"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Trạng thái không hợp lệ."));

    when(stayService.cancelStay(99L))
        .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn."));
    mockMvc
        .perform(patch("/api/stays/99/cancel"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("Không tìm thấy đơn."));

    when(stayService.createStay(any()))
        .thenReturn(
            new StayResponse(
                10L,
                "Coco",
                "Hoa",
                KennelType.SMALL,
                LocalDate.of(2026, 12, 24),
                2,
                400_000,
                StayStatus.BOOKED,
                0,
                0,
                0,
                null));
    mockMvc
        .perform(
            post("/api/stays")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "petName": "Coco",
                      "ownerName": "Hoa",
                      "kennelType": "SMALL",
                      "checkInDate": "2026-12-24",
                      "nights": 2
                    }
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.totalPrice").value(400000));
  }
}
