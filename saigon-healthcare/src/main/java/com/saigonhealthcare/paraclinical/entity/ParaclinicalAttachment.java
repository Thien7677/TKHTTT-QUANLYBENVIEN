package com.saigonhealthcare.paraclinical.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * File attachment (PDF or medical image) uploaded for a paraclinical order.
 */
@Entity
@Table(name = "paraclinical_attachments")
public class ParaclinicalAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private ParaclinicalOrder order;

    @Column(nullable = false, length = 255)
    private String originalFileName;

    @Column(nullable = false, unique = true, length = 120)
    private String storedFileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private long fileSize;

    @Column(nullable = false, length = 60)
    private String uploadedByUsername;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    protected ParaclinicalAttachment() {
    }

    public ParaclinicalAttachment(
            ParaclinicalOrder order,
            String originalFileName,
            String storedFileName,
            String contentType,
            long fileSize,
            String uploadedByUsername) {
        this.order = order;
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.uploadedByUsername = uploadedByUsername;
        this.uploadedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public ParaclinicalOrder getOrder() {
        return order;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getUploadedByUsername() {
        return uploadedByUsername;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
