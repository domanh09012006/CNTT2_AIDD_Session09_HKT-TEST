package com.pawcare.service;

import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional boundary for atomic stay persistence and capacity checks.
 */
@Service
public class StayTransactionService {
  private final StayRepository stayRepository;

  public StayTransactionService(StayRepository stayRepository) {
    this.stayRepository = stayRepository;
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
  public void backfillCompletedFinalAmount() {
    stayRepository.backfillCompletedFinalAmount();
  }
}
