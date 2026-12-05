package com.scholarshipguide.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "scholarship_field")
public class ScholarshipField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scholarship_id")
    private Scholarship scholarship;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(name = "field_value", nullable = false, length = 1000)
    private String value;

    @Column(nullable = false)
    private int position;

    protected ScholarshipField() {
    }

    public ScholarshipField(Scholarship scholarship, String label, String value, int position) {
        this.scholarship = scholarship;
        this.label = label;
        this.value = value;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }

    public int getPosition() {
        return position;
    }
}
