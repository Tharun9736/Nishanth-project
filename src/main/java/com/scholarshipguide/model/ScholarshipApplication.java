package com.scholarshipguide.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "scholarship_application",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_email", "scholarship_id"}))
public class ScholarshipApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false)
    private String userEmail;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scholarship_id")
    private Scholarship scholarship;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(length = 20)
    private String phone;

    @Column(length = 1000)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @Column(name = "status_note", length = 1000)
    private String statusNote;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt = LocalDateTime.now();

    public String getStatusNote() {
        return statusNote;
    }

    public void setStatusNote(String statusNote) {
        this.statusNote = statusNote;
    }

    public void resubmit(String fullName, String phone, String note) {
        this.fullName = fullName;
        this.phone = phone;
        this.note = note;
        this.status = ApplicationStatus.PENDING;
        this.statusNote = null;
        this.appliedAt = LocalDateTime.now();
    }

    protected ScholarshipApplication() {
    }

    public ScholarshipApplication(String userEmail, Scholarship scholarship, String fullName, String phone, String note) {
        this.userEmail = userEmail;
        this.scholarship = scholarship;
        this.fullName = fullName;
        this.phone = phone;
        this.note = note;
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

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getNote() {
        return note;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }
}
