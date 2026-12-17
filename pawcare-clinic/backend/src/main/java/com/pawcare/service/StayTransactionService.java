package com.pawcare.service;

import com.pawcare.dto.RescheduleHistoryResponse;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional boundary for atomic stay persistence, rescheduling, and capacity checks.
 */
@Service
public class StayTransactionService {
  private static final int MAX_RESCHEDULE_COUNT = 2;
  private static final BigDecimal RATE_15_PERCENT = new BigDecimal("0.15");
  private static final BigDecimal RATE_30_PERCENT = new BigDecimal("0.30");
  private static final BigDecimal RATE_10_PERCENT = new BigDecimal("0.10");
  private static final int MAX_LOYALTY_DISCOUNT = 100_000;
  private static final int MIN_NIGHTS_FOR_PAW10 = 2;
  private static final String LOYALTY_CODE_PAW10 = "PAW10";

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;

  public StayTransactionService(
      StayRepository stayRepository, RescheduleLogRepository rescheduleLogRepository) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
  }

  @Transactional
  public StayResponse createStayTransactional(
      String petName, String ownerName, KennelType kennelType, LocalDate checkInDate, int nights) {
    int bookedCount =
        stayRepository.findBookedForUpdate(checkInDate, kennelType, StayStatus.BOOKED).size();
    if (bookedCount >= KennelType.MAX_CAPACITY_PER_DAY) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Ngày "
              + checkInDate
              + " đã đầy sức chứa ("
              + KennelType.MAX_CAPACITY_PER_DAY
              + " chuồng) cho loại "
              + kennelType
              + ".");
    }

    Stay stay = new Stay();
    stay.setPetName(petName);
    stay.setOwnerName(ownerName);
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(nights);
    stay.setTotalPrice(kennelType.getPricePerNight() * nights);
    stay.setStatus(StayStatus.BOOKED);
    stay.setRescheduleCount(0);
    stay.setTotalFee(0);
    stay.setDiscount(0);
    stay.setFinalAmount(null);

    return StayResponse.from(stayRepository.save(stay));
  }

  @Transactional
  public StayResponse cancelStayTransactional(Long id) {
    Stay stay =
        stayRepository
            .findByIdForUpdate(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + "."));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Chỉ có thể huỷ đơn đang ở trạng thái BOOKED (trạng thái hiện tại: "
              + stay.getStatus()
              + ").");
    }

    stay.setStatus(StayStatus.CANCELLED);
    return StayResponse.from(stayRepository.save(stay));
  }

  @Transactional
  public RescheduleResponse rescheduleStayTransactional(
      Long id, LocalDate newCheckInDate, LocalDate today) {
    Stay stay =
        stayRepository
            .findByIdForUpdate(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + "."));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Chỉ có thể đổi lịch cho đơn đang ở trạng thái BOOKED (trạng thái hiện tại: "
              + stay.getStatus()
              + ").");
    }

    LocalDate oldCheckInDate = stay.getCheckInDate();
    if (newCheckInDate.equals(oldCheckInDate)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Ngày nhận chuồng mới phải khác ngày nhận chuồng hiện tại.");
    }

    long daysNotice = ChronoUnit.DAYS.between(today, oldCheckInDate);
    if (daysNotice < 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Không thể đổi lịch vì đơn đã quá ngày nhận chuồng (" + oldCheckInDate + ").");
    }

    if (stay.getRescheduleCount() >= MAX_RESCHEDULE_COUNT) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Đơn lưu trú #" + id + " đã đạt giới hạn tối đa " + MAX_RESCHEDULE_COUNT + " lần đổi lịch.");
    }

    int bookedCount =
        stayRepository
            .findBookedForUpdate(newCheckInDate, stay.getKennelType(), StayStatus.BOOKED)
            .size();
    if (bookedCount >= KennelType.MAX_CAPACITY_PER_DAY) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Ngày "
              + newCheckInDate
              + " đã đầy sức chứa ("
              + KennelType.MAX_CAPACITY_PER_DAY
              + " chuồng) cho loại "
              + stay.getKennelType()
              + ".");
    }

    int fee = calculateRescheduleFee(stay.getTotalPrice(), daysNotice);

    stay.setCheckInDate(newCheckInDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay savedStay = stayRepository.save(stay);

    RescheduleLog log = new RescheduleLog();
    log.setStay(savedStay);
    log.setOldCheckInDate(oldCheckInDate);
    log.setNewCheckInDate(newCheckInDate);
    log.setDaysNotice((int) daysNotice);
    log.setFee(fee);
    log.setPerformedDate(today);
    rescheduleLogRepository.save(log);

    List<RescheduleHistoryResponse> history =
        rescheduleLogRepository.findByStayIdOrderByIdAsc(id).stream()
            .map(RescheduleHistoryResponse::from)
            .toList();

    return new RescheduleResponse(StayResponse.from(savedStay), fee, history);
  }

  @Transactional
  public StayResponse completeStayTransactional(Long id, String rawLoyaltyCode) {
    Stay stay =
        stayRepository
            .findByIdForUpdate(id)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + "."));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Chỉ có thể hoàn tất đơn đang ở trạng thái BOOKED (trạng thái hiện tại: "
              + stay.getStatus()
              + ").");
    }

    int discount = calculateDiscount(stay, rawLoyaltyCode);
    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;

    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);
    stay.setStatus(StayStatus.COMPLETED);
    return StayResponse.from(stayRepository.save(stay));
  }

  @Transactional
  public void backfillCompletedFinalAmount() {
    stayRepository.backfillCompletedFinalAmount();
  }

  private int calculateDiscount(Stay stay, String rawLoyaltyCode) {
    String normalized = rawLoyaltyCode == null ? "" : rawLoyaltyCode.trim();
    if (normalized.isEmpty()) {
      return 0;
    }
    if (!LOYALTY_CODE_PAW10.equals(normalized)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Mã ưu đãi không hợp lệ. Chỉ hỗ trợ mã PAW10.");
    }
    if (stay.getNights() < MIN_NIGHTS_FOR_PAW10) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Mã ưu đãi PAW10 chỉ áp dụng cho đơn từ " + MIN_NIGHTS_FOR_PAW10 + " đêm trở lên.");
    }
    int rawDiscount =
        BigDecimal.valueOf(stay.getTotalPrice())
            .multiply(RATE_10_PERCENT)
            .setScale(0, RoundingMode.HALF_UP)
            .intValueExact();
    return Math.min(rawDiscount, MAX_LOYALTY_DISCOUNT);
  }

  private int calculateRescheduleFee(int totalPrice, long daysNotice) {
    if (daysNotice >= 3) {
      return 0;
    }
    BigDecimal rate = daysNotice == 0 ? RATE_30_PERCENT : RATE_15_PERCENT;
    return BigDecimal.valueOf(totalPrice)
        .multiply(rate)
        .setScale(0, RoundingMode.HALF_UP)
        .intValueExact();
  }
}
