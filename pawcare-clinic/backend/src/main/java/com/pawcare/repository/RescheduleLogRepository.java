package com.pawcare.repository;

import com.pawcare.entity.RescheduleLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for reschedule history logs.
 */
public interface RescheduleLogRepository extends JpaRepository<RescheduleLog, Long> {
  List<RescheduleLog> findByStayIdOrderByIdAsc(Long stayId);
}
