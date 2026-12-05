package com.scholarshipguide.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "application_file")
public class ApplicationFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "doc_label", length = 130)
    private String docLabel;

    @Column(name = "file_name", nullable = false, length = 120)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 60)
    private String contentType;

    @Column(name = "byte_size", nullable = false)
    private int byteSize;

    @Column(nullable = false, length = 1_048_576)
    private byte[] data;

    protected ApplicationFile() {
    }

    public ApplicationFile(Long applicationId, String docLabel, String fileName, String contentType, byte[] data) {
        this.applicationId = applicationId;
        this.docLabel = docLabel;
        this.fileName = fileName;
        this.contentType = contentType;
        this.byteSize = data.length;
        this.data = data;
    }

    public Long getId() {
        return id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data;
    }
}
