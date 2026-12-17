package com.pawcare.service;

import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.DailyRevenueResponse;
import com.pawcare.dto.KennelCapacityResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.repository.StayRepository;
import com.pawcare.validation.DateValidator;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds daily kennel capacity and revenue reports.
 */
@Service
public class ReportService {
  private final StayRepository stayRepository;

  public ReportService(StayRepository stayRepository) {
    this.stayRepository = stayRepository;
  }

  @Transactional(readOnly = true)
  public DailyReportResponse getDailyReport(String rawDate) {
    LocalDate reportDate = DateValidator.parseStrictDate(rawDate, "Ngày báo cáo");

    int smallUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                reportDate, KennelType.SMALL, StayStatus.BOOKED);
    int largeUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                reportDate, KennelType.LARGE, StayStatus.BOOKED);

    Map<String, KennelCapacityResponse> capacity = new LinkedHashMap<>();
    capacity.put(
        KennelType.SMALL.name(),
        new KennelCapacityResponse(
            KennelType.MAX_CAPACITY_PER_DAY,
            smallUsed,
            Math.max(0, KennelType.MAX_CAPACITY_PER_DAY - smallUsed)));
    capacity.put(
        KennelType.LARGE.name(),
        new KennelCapacityResponse(
            KennelType.MAX_CAPACITY_PER_DAY,
            largeUsed,
            Math.max(0, KennelType.MAX_CAPACITY_PER_DAY - largeUsed)));

    List<Stay> completedStays =
        stayRepository.findByCheckInDateAndStatusOrderByIdAsc(reportDate, StayStatus.COMPLETED);

    long grossRevenue = 0;
    long totalFee = 0;
    long totalDiscount = 0;
    long netRevenue = 0;
    for (Stay stay : completedStays) {
      grossRevenue += stay.getTotalPrice();
      totalFee += stay.getTotalFee();
      totalDiscount += stay.getDiscount();
      int resolvedFinalAmount =
          stay.getFinalAmount() != null
              ? stay.getFinalAmount()
              : (stay.getTotalPrice() + stay.getTotalFee() - stay.getDiscount());
      netRevenue += resolvedFinalAmount;
    }

    DailyRevenueResponse revenue =
        new DailyRevenueResponse(
            completedStays.size(), grossRevenue, totalFee, totalDiscount, netRevenue);

    return new DailyReportResponse(reportDate.toString(), capacity, revenue);
  }
}
