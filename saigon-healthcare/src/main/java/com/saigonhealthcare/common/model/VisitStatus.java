package com.saigonhealthcare.common.model;

/**
 * Clinical visit lifecycle states shared across Reception, Examination, and Paraclinical modules.
 */
public enum VisitStatus {
    IN_PROGRESS,
    WAITING_PARACLINICAL,
    WAITING_CONCLUSION,
    COMPLETED
}
