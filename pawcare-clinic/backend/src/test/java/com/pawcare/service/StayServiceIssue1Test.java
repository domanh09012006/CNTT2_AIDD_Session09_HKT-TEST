package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class StayServiceIssue1Test {
  private StayRepository stayRepository;
  private RescheduleLogRepository rescheduleLogRepository;
  private StayTransactionService transactionService;
  private StayService stayService;

  @BeforeEach
  void setUp() {
    stayRepository = mock(StayRepository.class);
    rescheduleLogRepository = mock(RescheduleLogRepository.class);
    transactionService = new StayTransactionService(stayRepository, rescheduleLogRepository);
    stayService =
        new StayService(
            stayRepository,
            rescheduleLogRepository,
            transactionService,
            new CapacityLockManager(),
            new ClinicClock("2026-12-20"));
  }

  @Test
  void listStaysTrimsPetNameAndValidatesStatus() {
    when(stayRepository.searchStays("milo", StayStatus.BOOKED)).thenReturn(List.of());
    List<StayResponse> result = stayService.listStays("  milo  ", "booked");
    assertEquals(0, result.size());
    verify(stayRepository).searchStays("milo", StayStatus.BOOKED);

    ApiException invalidStatus =
        assertThrows(ApiException.class, () -> stayService.listStays("milo", "INVALID"));
    assertEquals(HttpStatus.BAD_REQUEST, invalidStatus.getStatus());
  }

  @Test
  void createStayCalculatesTotalPriceForSmallAndLargeAndEnforcesCapacityPerType() {
    LocalDate date = LocalDate.of(2026, 12, 26);
    when(stayRepository.findBookedForUpdate(date, KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(List.of(new Stay(), new Stay(), new Stay(), new Stay()));

    ApiException fullSmall =
        assertThrows(
            ApiException.class,
            () ->
                stayService.createStay(
                    new CreateStayRequest("Corgi", "Owner", "SMALL", "2026-12-26", 2)));
    assertEquals(HttpStatus.CONFLICT, fullSmall.getStatus());

    when(stayRepository.findBookedForUpdate(date, KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(List.of());
    when(stayRepository.save(any(Stay.class)))
        .thenAnswer(
            inv -> {
              Stay s = inv.getArgument(0);
              s.setId(10L);
              return s;
            });

    StayResponse created =
        stayService.createStay(new CreateStayRequest(" Rex ", " Lan ", "LARGE", "2026-12-26", 3));
    assertEquals(10L, created.id());
    assertEquals("Rex", created.petName());
    assertEquals("Lan", created.ownerName());
    assertEquals(750_000, created.totalPrice());
    assertEquals(StayStatus.BOOKED, created.status());
    assertNull(created.finalAmount());
  }

  @Test
  void createStayRejectsInvalidInputsAndAllowsBoundaryNightsAndToday() {
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("   ", "Owner", "SMALL", "2026-12-20", 1)));
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("Milo", "Owner", "MEDIUM", "2026-12-20", 1)));
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("Milo", "Owner", "SMALL", "2026-12-19", 1)));
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("Milo", "Owner", "SMALL", "2026-02-31", 1)));
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("Milo", "Owner", "SMALL", "2026-12-20", 0)));
    assertThrows(
        ApiException.class,
        () -> stayService.createStay(new CreateStayRequest("Milo", "Owner", "SMALL", "2026-12-20", 31)));

    when(stayRepository.findBookedForUpdate(
            eq(LocalDate.of(2026, 12, 20)), eq(KennelType.SMALL), eq(StayStatus.BOOKED)))
        .thenReturn(List.of());
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    StayResponse thirtyNights =
        stayService.createStay(new CreateStayRequest("Milo", "Owner", "SMALL", "2026-12-20", 30));
    assertEquals(6_000_000, thirtyNights.totalPrice());
  }

  @Test
  void cancelStayAllowsBookedAndRejectsCancelledCompletedOrMissing() {
    Stay booked = new Stay();
    booked.setId(1L);
    booked.setStatus(StayStatus.BOOKED);
    when(stayRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(booked));
    when(stayRepository.save(booked)).thenReturn(booked);

    StayResponse cancelled = stayService.cancelStay(1L);
    assertEquals(StayStatus.CANCELLED, cancelled.status());
    verify(stayRepository, never()).delete(any());

    Stay alreadyCancelled = new Stay();
    alreadyCancelled.setId(4L);
    alreadyCancelled.setStatus(StayStatus.CANCELLED);
    when(stayRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(alreadyCancelled));
    ApiException ex409 = assertThrows(ApiException.class, () -> stayService.cancelStay(4L));
    assertEquals(HttpStatus.CONFLICT, ex409.getStatus());

    Stay completed = new Stay();
    completed.setId(5L);
    completed.setStatus(StayStatus.COMPLETED);
    when(stayRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(completed));
    ApiException exCompleted = assertThrows(ApiException.class, () -> stayService.cancelStay(5L));
    assertEquals(HttpStatus.CONFLICT, exCompleted.getStatus());

    when(stayRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
    ApiException ex404 = assertThrows(ApiException.class, () -> stayService.cancelStay(999L));
    assertEquals(HttpStatus.NOT_FOUND, ex404.getStatus());
  }
}
