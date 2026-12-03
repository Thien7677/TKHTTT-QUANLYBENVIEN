package com.saigonhealthcare.paraclinical.entity;

import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.model.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Paraclinical order issued by a doctor for a specific patient visit.
 */
@Entity
@Table(name = "paraclinical_orders")
public class ParaclinicalOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private ParaclinicalServiceItem serviceItem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ParaclinicalOrderStatus status;

    @Column(length = 4000)
    private String resultText;

    @Column(length = 2000)
    private String technicianNote;

    @Column(length = 500)
    private String correctionReason;

    @Column(length = 60)
    private String receivedByUsername;

    private LocalDateTime receivedAt;

    private LocalDateTime completedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    protected ParaclinicalOrder() {
    }

    public ParaclinicalOrder(
            String orderCode,
            Visit visit,
            ParaclinicalServiceItem serviceItem,
            PaymentStatus paymentStatus,
            ParaclinicalOrderStatus status) {
        this.orderCode = orderCode;
        this.visit = visit;
        this.serviceItem = serviceItem;
        this.paymentStatus = paymentStatus;
        this.status = status;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public Visit getVisit() {
        return visit;
    }

    public void setVisit(Visit visit) {
        this.visit = visit;
    }

    public ParaclinicalServiceItem getServiceItem() {
        return serviceItem;
    }

    public void setServiceItem(ParaclinicalServiceItem serviceItem) {
        this.serviceItem = serviceItem;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public ParaclinicalOrderStatus getStatus() {
        return status;
    }

    public void setStatus(ParaclinicalOrderStatus status) {
        this.status = status;
    }

    public String getResultText() {
        return resultText;
    }

    public void setResultText(String resultText) {
        this.resultText = resultText;
    }

    public String getTechnicianNote() {
        return technicianNote;
    }

    public void setTechnicianNote(String technicianNote) {
        this.technicianNote = technicianNote;
    }

    public String getCorrectionReason() {
        return correctionReason;
    }

    public void setCorrectionReason(String correctionReason) {
        this.correctionReason = correctionReason;
    }

    public String getReceivedByUsername() {
        return receivedByUsername;
    }

    public void setReceivedByUsername(String receivedByUsername) {
        this.receivedByUsername = receivedByUsername;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
