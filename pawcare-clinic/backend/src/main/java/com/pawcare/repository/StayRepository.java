package com.pawcare.repository;

import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for boarding stays.
 */
public interface StayRepository extends JpaRepository<Stay, Long> {
  @Query(
      "SELECT s FROM Stay s "
          + "WHERE (:petName IS NULL OR LOWER(s.petName) LIKE LOWER(CONCAT('%', :petName, '%'))) "
          + "AND (:status IS NULL OR s.status = :status) "
          + "ORDER BY s.id ASC")
  List<Stay> searchStays(@Param("petName") String petName, @Param("status") StayStatus status);

  long countByCheckInDateAndKennelTypeAndStatus(
      LocalDate checkInDate, KennelType kennelType, StayStatus status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM Stay s WHERE s.id = :id")
  Optional<Stay> findByIdForUpdate(@Param("id") Long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "SELECT s FROM Stay s "
          + "WHERE s.checkInDate = :checkInDate "
          + "AND s.kennelType = :kennelType "
          + "AND s.status = :status")
  List<Stay> findBookedForUpdate(
      @Param("checkInDate") LocalDate checkInDate,
      @Param("kennelType") KennelType kennelType,
      @Param("status") StayStatus status);

  List<Stay> findByCheckInDateAndStatusOrderByIdAsc(LocalDate checkInDate, StayStatus status);

  @Modifying
  @Query(
      "UPDATE Stay s SET s.finalAmount = (s.totalPrice + s.totalFee - s.discount) "
          + "WHERE s.status = com.pawcare.entity.StayStatus.COMPLETED AND s.finalAmount IS NULL")
  int backfillCompletedFinalAmount();
}
