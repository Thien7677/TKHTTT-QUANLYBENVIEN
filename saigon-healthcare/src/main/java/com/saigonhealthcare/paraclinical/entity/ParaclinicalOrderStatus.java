package com.saigonhealthcare.paraclinical.entity;

/**
 * Lifecycle states of a single paraclinical service order (UC-CLS).
 */
public enum ParaclinicalOrderStatus {
    WAITING_PAYMENT,
    PENDING,
    IN_PROGRESS,
    COMPLETED
}
