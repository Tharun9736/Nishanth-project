package com.scholarshipguide.service;

import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.repo.ScholarshipRepository;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final String PLACEHOLDER =
            "Sample entry. The admin should replace this with the official details from the scholarship portal.";

    private final ScholarshipRepository scholarships;

    public DataSeeder(ScholarshipRepository scholarships) {
        this.scholarships = scholarships;
    }

    @Override
    public void run(String... args) {
        if (scholarships.count() > 0) {
            return;
        }
        scholarships.save(sample("Sample Merit Scholarship", "Merit based", 45));
        scholarships.save(sample("Sample Need Based Scholarship", "Need based", 20));
        scholarships.save(sample("Sample Post Matric Scholarship", "Government", 75));
    }

    private Scholarship sample(String name, String type, int daysFromNow) {
        Scholarship s = new Scholarship();
        s.setName(name);
        s.setType(type);
        s.setEligibility(PLACEHOLDER);
        s.setDocuments(PLACEHOLDER);
        s.setHowToApply(PLACEHOLDER);
        s.setLastDate(LocalDate.now().plusDays(daysFromNow));
        return s;
    }
}
