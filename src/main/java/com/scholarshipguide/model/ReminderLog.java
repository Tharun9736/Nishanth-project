package com.scholarshipguide.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "reminder_log",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_email", "scholarship_id", "days_before"}))
public class ReminderLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false)
    private String userEmail;

    @Column(name = "scholarship_id", nullable = false)
    private Long scholarshipId;

    @Column(name = "days_before", nullable = false)
    private int threshold;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    protected ReminderLog() {
    }

    public ReminderLog(String userEmail, Long scholarshipId, int threshold) {
        this.userEmail = userEmail;
        this.scholarshipId = scholarshipId;
        this.threshold = threshold;
    }
}
