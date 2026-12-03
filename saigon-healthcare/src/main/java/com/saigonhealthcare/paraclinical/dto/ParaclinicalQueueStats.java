package com.saigonhealthcare.paraclinical.dto;

/**
 * Summary counts displayed on the 4 top KPI cards of the Paraclinical Queue screen.
 */
public record ParaclinicalQueueStats(
        long totalOrders,
        long waitingPaymentCount,
        long inProgressCount,
        long completedCount) {
}
