package com.scholarshipguide.repo;

import com.scholarshipguide.model.ReminderSubscription;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderSubscriptionRepository extends JpaRepository<ReminderSubscription, Long> {

    Optional<ReminderSubscription> findByUserEmailAndScholarshipId(String userEmail, Long scholarshipId);

    List<ReminderSubscription> findByUserEmailOrderByCreatedAtDesc(String userEmail);

    boolean existsByUserEmailAndScholarshipId(String userEmail, Long scholarshipId);

    long countByUserEmail(String userEmail);

    void deleteByScholarshipId(Long scholarshipId);
}
