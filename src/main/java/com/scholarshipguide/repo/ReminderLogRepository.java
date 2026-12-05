package com.scholarshipguide.repo;

import com.scholarshipguide.model.ReminderLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, Long> {

    boolean existsByUserEmailAndScholarshipIdAndThreshold(String userEmail, Long scholarshipId, int threshold);

    void deleteByScholarshipId(Long scholarshipId);
}
