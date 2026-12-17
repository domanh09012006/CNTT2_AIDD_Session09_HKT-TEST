package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pawcare.dto.DailyReportResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ReportServiceTest {
  private StayRepository stayRepository;
  private ReportService reportService;

  @BeforeEach
  void setUp() {
    stayRepository = mock(StayRepository.class);
    reportService = new ReportService(stayRepository);
  }

  @Test
  void dailyReportReturnsSeparateCapacityAndAggregatedCompletedRevenue() {
    LocalDate date = LocalDate.of(2026, 12, 24);
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            date, KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(1L);
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            date, KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(0L);

    Stay completed = new Stay();
    completed.setId(2L);
    completed.setTotalPrice(600_000);
    completed.setTotalFee(90_000);
    completed.setDiscount(60_000);
    completed.setFinalAmount(630_000);
    completed.setStatus(StayStatus.COMPLETED);
    when(stayRepository.findByCheckInDateAndStatusOrderByIdAsc(date, StayStatus.COMPLETED))
        .thenReturn(List.of(completed));

    DailyReportResponse report = reportService.getDailyReport("2026-12-24");
    assertEquals("2026-12-24", report.date());
    assertEquals(4, report.capacity().get("SMALL").total());
    assertEquals(1, report.capacity().get("SMALL").used());
    assertEquals(3, report.capacity().get("SMALL").available());
    assertEquals(4, report.capacity().get("LARGE").available());
    assertEquals(1, report.revenue().completedCount());
    assertEquals(600_000L, report.revenue().grossRevenue());
    assertEquals(90_000L, report.revenue().totalFee());
    assertEquals(60_000L, report.revenue().totalDiscount());
    assertEquals(630_000L, report.revenue().netRevenue());
  }

  @Test
  void dailyReportReturnsZeroMetricsOnEmptyDateAndRejectsInvalidDates() {
    LocalDate emptyDate = LocalDate.of(2026, 12, 29);
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            emptyDate, KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(0L);
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            emptyDate, KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(0L);
    when(stayRepository.findByCheckInDateAndStatusOrderByIdAsc(emptyDate, StayStatus.COMPLETED))
        .thenReturn(List.of());

    DailyReportResponse report = reportService.getDailyReport("2026-12-29");
    assertEquals(0, report.revenue().completedCount());
    assertEquals(0L, report.revenue().grossRevenue());
    assertEquals(0L, report.revenue().totalFee());
    assertEquals(0L, report.revenue().totalDiscount());
    assertEquals(0L, report.revenue().netRevenue());

    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> reportService.getDailyReport(null)).getStatus());
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> reportService.getDailyReport("2026-02-31"))
            .getStatus());
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> reportService.getDailyReport("26-12-2026"))
            .getStatus());
  }
}
