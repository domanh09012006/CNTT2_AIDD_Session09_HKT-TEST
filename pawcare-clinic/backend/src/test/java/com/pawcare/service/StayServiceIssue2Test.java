package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class StayServiceIssue2Test {
  private StayRepository stayRepository;
  private RescheduleLogRepository rescheduleLogRepository;
  private StayService stayService;

  @BeforeEach
  void setUp() {
    stayRepository = mock(StayRepository.class);
    rescheduleLogRepository = mock(RescheduleLogRepository.class);
    StayTransactionService txService =
        new StayTransactionService(stayRepository, rescheduleLogRepository);
    stayService =
        new StayService(
            stayRepository,
            rescheduleLogRepository,
            txService,
            new CapacityLockManager(),
            new ClinicClock("2026-12-20"));
  }

  private Stay createStay(
      Long id, KennelType type, LocalDate date, int totalPrice, StayStatus status, int resCount) {
    Stay stay = new Stay();
    stay.setId(id);
    stay.setPetName("Pet" + id);
    stay.setOwnerName("Owner" + id);
    stay.setKennelType(type);
    stay.setCheckInDate(date);
    stay.setNights(2);
    stay.setTotalPrice(totalPrice);
    stay.setStatus(status);
    stay.setRescheduleCount(resCount);
    stay.setTotalFee(0);
    return stay;
  }

  @Test
  void rescheduleCalculatesZeroFeeForThreeOrMoreDaysNotice() {
    Stay milo = createStay(1L, KennelType.SMALL, LocalDate.of(2026, 12, 23), 400_000, StayStatus.BOOKED, 0);
    when(stayRepository.findById(1L)).thenReturn(Optional.of(milo));
    when(stayRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(milo));
    when(stayRepository.findBookedForUpdate(
            LocalDate.of(2026, 12, 27), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(List.of());
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    List<RescheduleLog> savedLogs = new ArrayList<>();
    when(rescheduleLogRepository.save(any(RescheduleLog.class)))
        .thenAnswer(
            inv -> {
              RescheduleLog log = inv.getArgument(0);
              log.setId(1L);
              savedLogs.add(log);
              return log;
            });
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(1L)).thenReturn(savedLogs);

    RescheduleResponse res = stayService.rescheduleStay(1L, new RescheduleRequest("2026-12-27"));
    assertEquals(0, res.fee());
    assertEquals(0, res.stay().totalFee());
    assertEquals(1, res.stay().rescheduleCount());
    assertEquals(LocalDate.of(2026, 12, 27), res.stay().checkInDate());
    assertEquals(400_000, res.stay().totalPrice());
    assertEquals(1, res.history().size());
    assertEquals(3, res.history().get(0).daysNotice());
    assertEquals(LocalDate.of(2026, 12, 20), res.history().get(0).performedDate());
  }

  @Test
  void rescheduleCalculates15PercentFor1Or2DaysAndAccumulatesSecondReschedule() {
    Stay bong = createStay(2L, KennelType.SMALL, LocalDate.of(2026, 12, 22), 600_000, StayStatus.BOOKED, 0);
    when(stayRepository.findById(2L)).thenReturn(Optional.of(bong));
    when(stayRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(bong));
    when(stayRepository.findBookedForUpdate(any(), any(), any())).thenReturn(List.of());
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    List<RescheduleLog> logs = new ArrayList<>();
    when(rescheduleLogRepository.save(any(RescheduleLog.class)))
        .thenAnswer(
            inv -> {
              RescheduleLog l = inv.getArgument(0);
              l.setId((long) (logs.size() + 1));
              logs.add(l);
              return l;
            });
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(2L)).thenReturn(logs);

    RescheduleResponse first = stayService.rescheduleStay(2L, new RescheduleRequest("2026-12-21"));
    assertEquals(90_000, first.fee());
    assertEquals(90_000, first.stay().totalFee());
    assertEquals(1, first.stay().rescheduleCount());

    RescheduleResponse second = stayService.rescheduleStay(2L, new RescheduleRequest("2026-12-24"));
    assertEquals(90_000, second.fee());
    assertEquals(180_000, second.stay().totalFee());
    assertEquals(2, second.stay().rescheduleCount());
    assertEquals(2, second.history().size());

    ApiException third =
        assertThrows(
            ApiException.class,
            () -> stayService.rescheduleStay(2L, new RescheduleRequest("2026-12-25")));
    assertEquals(HttpStatus.CONFLICT, third.getStatus());
  }

  @Test
  void rescheduleCalculates30PercentForSameDayAndChecksCapacityPerKennelType() {
    Stay lucky = createStay(3L, KennelType.LARGE, LocalDate.of(2026, 12, 20), 500_000, StayStatus.BOOKED, 0);
    when(stayRepository.findById(3L)).thenReturn(Optional.of(lucky));
    when(stayRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(lucky));
    when(stayRepository.findBookedForUpdate(
            LocalDate.of(2026, 12, 26), KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(List.of());
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    when(rescheduleLogRepository.save(any(RescheduleLog.class))).thenAnswer(inv -> inv.getArgument(0));
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(3L)).thenReturn(List.of());

    RescheduleResponse res = stayService.rescheduleStay(3L, new RescheduleRequest("2026-12-26"));
    assertEquals(150_000, res.fee());
    assertEquals(150_000, res.stay().totalFee());
  }

  @Test
  void rescheduleRejectsInvalidDatesStatusesPastStaysAndFullCapacity() {
    Stay smallBooked =
        createStay(1L, KennelType.SMALL, LocalDate.of(2026, 12, 25), 400_000, StayStatus.BOOKED, 0);
    when(stayRepository.findById(1L)).thenReturn(Optional.of(smallBooked));
    when(stayRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(smallBooked));

    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(1L, new RescheduleRequest("2026-02-31")))
            .getStatus());
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(1L, new RescheduleRequest("2026-12-19")))
            .getStatus());
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(1L, new RescheduleRequest("2026-12-25")))
            .getStatus());

    when(stayRepository.findBookedForUpdate(
            LocalDate.of(2026, 12, 26), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(List.of(new Stay(), new Stay(), new Stay(), new Stay()));
    assertEquals(
        HttpStatus.CONFLICT,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(1L, new RescheduleRequest("2026-12-26")))
            .getStatus());

    Stay pastBooked =
        createStay(11L, KennelType.SMALL, LocalDate.of(2026, 12, 19), 200_000, StayStatus.BOOKED, 0);
    when(stayRepository.findById(11L)).thenReturn(Optional.of(pastBooked));
    when(stayRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(pastBooked));
    assertEquals(
        HttpStatus.CONFLICT,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(11L, new RescheduleRequest("2026-12-27")))
            .getStatus());

    Stay cancelled =
        createStay(4L, KennelType.SMALL, LocalDate.of(2026, 12, 28), 200_000, StayStatus.CANCELLED, 0);
    when(stayRepository.findById(4L)).thenReturn(Optional.of(cancelled));
    when(stayRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(cancelled));
    assertEquals(
        HttpStatus.CONFLICT,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(4L, new RescheduleRequest("2026-12-29")))
            .getStatus());

    when(stayRepository.findById(999L)).thenReturn(Optional.empty());
    assertEquals(
        HttpStatus.NOT_FOUND,
        assertThrows(
                ApiException.class,
                () -> stayService.rescheduleStay(999L, new RescheduleRequest("2026-12-29")))
            .getStatus());

    verify(rescheduleLogRepository, never()).save(any());
  }
}
