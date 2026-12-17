package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class StayServiceIssue3Test {
  private StayRepository stayRepository;
  private StayService stayService;

  @BeforeEach
  void setUp() {
    stayRepository = mock(StayRepository.class);
    RescheduleLogRepository logRepository = mock(RescheduleLogRepository.class);
    StayTransactionService txService = new StayTransactionService(stayRepository, logRepository);
    stayService =
        new StayService(
            stayRepository,
            logRepository,
            txService,
            new CapacityLockManager(),
            new ClinicClock("2026-12-20"));
  }

  private Stay bookedStay(Long id, int nights, int totalPrice, int totalFee) {
    Stay stay = new Stay();
    stay.setId(id);
    stay.setPetName("Pet" + id);
    stay.setOwnerName("Owner" + id);
    stay.setKennelType(KennelType.SMALL);
    stay.setCheckInDate(LocalDate.of(2026, 12, 24));
    stay.setNights(nights);
    stay.setTotalPrice(totalPrice);
    stay.setTotalFee(totalFee);
    stay.setStatus(StayStatus.BOOKED);
    return stay;
  }

  @Test
  void completeStayWithoutCodeSetsZeroDiscountAndPersistsFinalAmount() {
    Stay stay = bookedStay(1L, 2, 400_000, 0);
    when(stayRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stay));
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    StayResponse res = stayService.completeStay(1L, null);
    assertEquals(StayStatus.COMPLETED, res.status());
    assertEquals(0, res.discount());
    assertEquals(400_000, res.finalAmount());
  }

  @Test
  void completeStayWithPaw10Calculates10PercentAndCapsAt100k() {
    Stay bong = bookedStay(2L, 3, 600_000, 90_000);
    when(stayRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(bong));
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    StayResponse bongDone = stayService.completeStay(2L, new CompleteStayRequest(" PAW10 "));
    assertEquals(60_000, bongDone.discount());
    assertEquals(630_000, bongDone.finalAmount());
    assertEquals(StayStatus.COMPLETED, bongDone.status());

    Stay longStay = bookedStay(10L, 6, 1_500_000, 0);
    when(stayRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(longStay));
    StayResponse capped = stayService.completeStay(10L, new CompleteStayRequest("PAW10"));
    assertEquals(100_000, capped.discount());
    assertEquals(1_400_000, capped.finalAmount());
  }

  @Test
  void completeStayRejectsInvalidCodeSingleNightPaw10AndNonBookedStatuses() {
    Stay oneNight = bookedStay(6L, 1, 200_000, 0);
    when(stayRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(oneNight));

    ApiException singleNightEx =
        assertThrows(
            ApiException.class,
            () -> stayService.completeStay(6L, new CompleteStayRequest("PAW10")));
    assertEquals(HttpStatus.BAD_REQUEST, singleNightEx.getStatus());

    ApiException badCodeEx =
        assertThrows(
            ApiException.class,
            () -> stayService.completeStay(6L, new CompleteStayRequest("VIP99")));
    assertEquals(HttpStatus.BAD_REQUEST, badCodeEx.getStatus());

    Stay completed = bookedStay(5L, 2, 500_000, 0);
    completed.setStatus(StayStatus.COMPLETED);
    when(stayRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(completed));
    assertEquals(
        HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.completeStay(5L, null)).getStatus());

    Stay cancelled = bookedStay(4L, 1, 200_000, 0);
    cancelled.setStatus(StayStatus.CANCELLED);
    when(stayRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cancelled));
    assertEquals(
        HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.completeStay(4L, null)).getStatus());

    when(stayRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
    assertEquals(
        HttpStatus.NOT_FOUND,
        assertThrows(ApiException.class, () -> stayService.completeStay(999L, null)).getStatus());
  }
}
