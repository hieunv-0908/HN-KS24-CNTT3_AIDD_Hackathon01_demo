package com.pawcare.repository;

import com.pawcare.model.StayRescheduleHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StayRescheduleHistoryRepository extends JpaRepository<StayRescheduleHistory, Long> {
  List<StayRescheduleHistory> findByStayIdOrderByIdAsc(Long stayId);
}
