package com.pawcare.service;

import com.pawcare.config.ClinicClock;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleHistoryResponse;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import com.pawcare.validation.DateValidator;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service coordinating validation, locking, and stay workflows.
 */
@Service
public class StayService {
  private static final int MAX_NAME_LENGTH = 100;
  private static final int MIN_NIGHTS = 1;
  private static final int MAX_NIGHTS = 30;

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final StayTransactionService transactionService;
  private final CapacityLockManager capacityLockManager;
  private final ClinicClock clinicClock;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      StayTransactionService transactionService,
      CapacityLockManager capacityLockManager,
      ClinicClock clinicClock) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.transactionService = transactionService;
    this.capacityLockManager = capacityLockManager;
    this.clinicClock = clinicClock;
  }

  @Transactional(readOnly = true)
  public List<StayResponse> listStays(String rawPetName, String rawStatus) {
    String normalizedPetName = normalizeOptionalSearch(rawPetName);
    StayStatus statusFilter = parseOptionalStatus(rawStatus);
    return stayRepository.searchStays(normalizedPetName, statusFilter).stream()
        .map(StayResponse::from)
        .toList();
  }

  public StayResponse createStay(CreateStayRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Dữ liệu tạo đơn không được để trống.");
    }

    String petName = requireNonBlankText(request.getPetName(), "Tên thú cưng");
    String ownerName = requireNonBlankText(request.getOwnerName(), "Tên chủ nuôi");
    KennelType kennelType = parseKennelType(request.getKennelType());
    LocalDate checkInDate = DateValidator.parseStrictDate(request.getCheckInDate(), "Ngày nhận chuồng");
    if (checkInDate.isBefore(clinicClock.today())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Ngày nhận chuồng không được trước ngày hệ thống (" + clinicClock.todayIso() + ").");
    }

    Integer nights = request.getNights();
    if (nights == null || nights < MIN_NIGHTS || nights > MAX_NIGHTS) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Số đêm lưu trú phải là số nguyên từ " + MIN_NIGHTS + " đến " + MAX_NIGHTS + ".");
    }

    return capacityLockManager.executeWithSlotLock(
        checkInDate,
        kennelType,
        () ->
            transactionService.createStayTransactional(
                petName, ownerName, kennelType, checkInDate, nights));
  }

  public StayResponse cancelStay(Long id) {
    return transactionService.cancelStayTransactional(id);
  }

  public RescheduleResponse rescheduleStay(Long id, RescheduleRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Dữ liệu đổi lịch không được để trống.");
    }

    LocalDate today = clinicClock.today();
    LocalDate newCheckInDate =
        DateValidator.parseStrictDate(request.getNewCheckInDate(), "Ngày nhận chuồng mới");
    if (newCheckInDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Ngày nhận chuồng mới không được trước ngày hệ thống (" + clinicClock.todayIso() + ").");
    }

    Stay existing =
        stayRepository
            .findById(id)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + "."));

    return capacityLockManager.executeWithSlotLock(
        newCheckInDate,
        existing.getKennelType(),
        () -> transactionService.rescheduleStayTransactional(id, newCheckInDate, today));
  }

  @Transactional(readOnly = true)
  public List<RescheduleHistoryResponse> getRescheduleHistory(Long id) {
    if (!stayRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú #" + id + ".");
    }
    return rescheduleLogRepository.findByStayIdOrderByIdAsc(id).stream()
        .map(RescheduleHistoryResponse::from)
        .toList();
  }

  public StayResponse completeStay(Long id, CompleteStayRequest request) {
    String loyaltyCode = request == null ? null : request.getLoyaltyCode();
    return transactionService.completeStayTransactional(id, loyaltyCode);
  }

  private String normalizeOptionalSearch(String rawPetName) {
    if (rawPetName == null) {
      return null;
    }
    String trimmed = rawPetName.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private StayStatus parseOptionalStatus(String rawStatus) {
    if (rawStatus == null || rawStatus.trim().isEmpty()) {
      return null;
    }
    String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
    try {
      return StayStatus.valueOf(normalized);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Trạng thái không hợp lệ. Chỉ chấp nhận BOOKED, CANCELLED hoặc COMPLETED.");
    }
  }

  private String requireNonBlankText(String value, String fieldLabel) {
    if (value == null || value.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldLabel + " không được để trống.");
    }
    String trimmed = value.trim();
    if (trimmed.length() > MAX_NAME_LENGTH) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          fieldLabel + " không được vượt quá " + MAX_NAME_LENGTH + " ký tự.");
    }
    return trimmed;
  }

  private KennelType parseKennelType(String rawKennelType) {
    if (rawKennelType == null || rawKennelType.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Loại chuồng không được để trống.");
    }
    String normalized = rawKennelType.trim().toUpperCase(Locale.ROOT);
    try {
      return KennelType.valueOf(normalized);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Loại chuồng không hợp lệ. Chỉ chấp nhận SMALL hoặc LARGE.");
    }
  }
}
