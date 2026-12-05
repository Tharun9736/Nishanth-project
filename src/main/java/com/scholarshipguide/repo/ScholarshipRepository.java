package com.scholarshipguide.repo;

import com.scholarshipguide.model.Scholarship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipRepository extends JpaRepository<Scholarship, Long> {

    List<Scholarship> findByActiveTrueOrderByLastDateAscNameAsc();

    List<Scholarship> findAllByOrderByCreatedAtDesc();

    long countByActiveTrue();
}
