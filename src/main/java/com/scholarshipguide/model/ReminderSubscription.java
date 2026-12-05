package com.scholarshipguide.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "reminder_subscription",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_email", "scholarship_id"}))
public class ReminderSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false)
    private String userEmail;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scholarship_id")
    private Scholarship scholarship;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ReminderSubscription() {
    }

    public ReminderSubscription(String userEmail, Scholarship scholarship) {
        this.userEmail = userEmail;
        this.scholarship = scholarship;
    }

    public Long getId() {
        return id;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public Scholarship getScholarship() {
        return scholarship;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
