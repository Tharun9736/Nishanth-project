package com.scholarshipguide.repo;

import com.scholarshipguide.model.ApplicationStatus;
import com.scholarshipguide.model.ScholarshipApplication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<ScholarshipApplication, Long> {

    List<ScholarshipApplication> findByUserEmailOrderByAppliedAtDesc(String userEmail);

    List<ScholarshipApplication> findAllByOrderByAppliedAtDesc();

    List<ScholarshipApplication> findByStatusOrderByAppliedAtDesc(ApplicationStatus status);

    boolean existsByUserEmailAndScholarshipId(String userEmail, Long scholarshipId);

    long countByStatus(ApplicationStatus status);

    long countByUserEmail(String userEmail);

    java.util.Optional<ScholarshipApplication> findByUserEmailAndScholarshipId(String userEmail, Long scholarshipId);

    List<ScholarshipApplication> findByScholarshipId(Long scholarshipId);

    long countByScholarshipId(Long scholarshipId);

    void deleteByScholarshipId(Long scholarshipId);
}
