package com.saigonhealthcare.paraclinical.service;

import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.PaymentStatus;
import com.saigonhealthcare.common.model.VisitStatus;
import com.saigonhealthcare.common.service.VisitService;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalQueueStats;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalResultForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrderStatus;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.repository.ParaclinicalOrderRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates the Paraclinical Order lifecycle: intake, payment guard, results, and visit status sync.
 */
@Service
@Transactional
public class ParaclinicalOrderService {

    private final ParaclinicalOrderRepository orderRepository;
    private final ParaclinicalCatalogService catalogService;
    private final VisitService visitService;

    public ParaclinicalOrderService(
            ParaclinicalOrderRepository orderRepository,
            ParaclinicalCatalogService catalogService,
            VisitService visitService) {
        this.orderRepository = orderRepository;
        this.catalogService = catalogService;
        this.visitService = visitService;
    }

    public ParaclinicalOrder createOrder(
            String orderCode,
            Long visitId,
            Long serviceId,
            PaymentStatus paymentStatus) {
        if (orderRepository.findByOrderCode(orderCode).isPresent()) {
            throw new BusinessException("Paraclinical order code already exists: " + orderCode);
        }
        Visit visit = visitService.getRequiredVisit(visitId);
        if (visit.getStatus() == VisitStatus.COMPLETED) {
            throw new BusinessException("Cannot add paraclinical order to a completed visit");
        }
        ParaclinicalServiceItem serviceItem = catalogService.getRequiredService(serviceId);
        ParaclinicalOrderStatus initialStatus = paymentStatus == PaymentStatus.PAID
                ? ParaclinicalOrderStatus.PENDING
                : ParaclinicalOrderStatus.WAITING_PAYMENT;

        ParaclinicalOrder order = new ParaclinicalOrder(orderCode, visit, serviceItem, paymentStatus, initialStatus);
        ParaclinicalOrder saved = orderRepository.save(order);

        if (visit.getStatus() == VisitStatus.IN_PROGRESS || visit.getStatus() == VisitStatus.WAITING_CONCLUSION) {
            visitService.updateStatus(visit.getId(), VisitStatus.WAITING_PARACLINICAL);
        }
        return saved;
    }

    public ParaclinicalOrder markOrderPaid(Long orderId) {
        ParaclinicalOrder order = getRequiredOrder(orderId);
        order.setPaymentStatus(PaymentStatus.PAID);
        if (order.getStatus() == ParaclinicalOrderStatus.WAITING_PAYMENT) {
            order.setStatus(ParaclinicalOrderStatus.PENDING);
        }
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    public ParaclinicalOrder receiveOrder(Long orderId, String technicianUsername) {
        ParaclinicalOrder order = getRequiredOrder(orderId);
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BusinessException("Order cannot be received before payment is completed");
        }
        if (order.getStatus() != ParaclinicalOrderStatus.PENDING) {
            throw new BusinessException("Only pending paid orders can be received");
        }
        order.setStatus(ParaclinicalOrderStatus.IN_PROGRESS);
        order.setReceivedByUsername(technicianUsername);
        order.setReceivedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    public ParaclinicalOrder saveDraftResult(Long orderId, ParaclinicalResultForm form) {
        ParaclinicalOrder order = getRequiredOrder(orderId);
        if (order.getStatus() != ParaclinicalOrderStatus.IN_PROGRESS) {
            throw new BusinessException("Only in-progress orders can save draft results");
        }
        order.setResultText(normalize(form.getResultText()));
        order.setTechnicianNote(normalize(form.getTechnicianNote()));
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    public ParaclinicalOrder completeOrder(Long orderId, ParaclinicalResultForm form) {
        ParaclinicalOrder order = getRequiredOrder(orderId);
        if (order.getStatus() != ParaclinicalOrderStatus.IN_PROGRESS) {
            throw new BusinessException("Only in-progress orders can be completed");
        }
        String resultText = normalize(form.getResultText());
        if (resultText.isBlank()) {
            throw new BusinessException("Result text is required to complete the service");
        }
        order.setResultText(resultText);
        order.setTechnicianNote(normalize(form.getTechnicianNote()));
        order.setStatus(ParaclinicalOrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        ParaclinicalOrder saved = orderRepository.save(order);

        syncVisitWaitingConclusionIfAllCompleted(order.getVisit().getId());
        return saved;
    }

    public ParaclinicalOrder correctCompletedResult(Long orderId, ParaclinicalResultForm form) {
        ParaclinicalOrder order = getRequiredOrder(orderId);
        if (order.getStatus() != ParaclinicalOrderStatus.COMPLETED) {
            throw new BusinessException("Only completed orders can undergo error correction");
        }
        if (order.getVisit().getStatus() == VisitStatus.COMPLETED) {
            throw new BusinessException("Cannot modify paraclinical result after visit is finalized");
        }
        String resultText = normalize(form.getResultText());
        String reason = normalize(form.getCorrectionReason());
        if (resultText.isBlank()) {
            throw new BusinessException("Corrected result text is required");
        }
        if (reason.isBlank()) {
            throw new BusinessException("Correction reason is required");
        }
        order.setResultText(resultText);
        order.setTechnicianNote(normalize(form.getTechnicianNote()));
        order.setCorrectionReason(reason);
        order.setUpdatedAt(LocalDateTime.now());
        return orderRepository.save(order);
    }

    private void syncVisitWaitingConclusionIfAllCompleted(Long visitId) {
        List<ParaclinicalOrder> visitOrders = orderRepository.findByVisitIdWithService(visitId);
        boolean allCompleted = !visitOrders.isEmpty()
                && visitOrders.stream().allMatch(o -> o.getStatus() == ParaclinicalOrderStatus.COMPLETED);
        if (allCompleted) {
            visitService.updateStatus(visitId, VisitStatus.WAITING_CONCLUSION);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    @Transactional(readOnly = true)
    public ParaclinicalOrder getRequiredOrder(Long orderId) {
        return orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new BusinessException("Paraclinical order not found: " + orderId));
    }

    @Transactional(readOnly = true)
    public List<ParaclinicalOrder> searchOrders(
            String keyword,
            Long serviceId,
            ParaclinicalOrderStatus status,
            PaymentStatus paymentStatus) {
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return orderRepository.searchQueue(normalizedKeyword, serviceId, status, paymentStatus);
    }

    @Transactional(readOnly = true)
    public List<ParaclinicalOrder> findVisitOrders(Long visitId) {
        return orderRepository.findByVisitIdWithService(visitId);
    }

    @Transactional(readOnly = true)
    public ParaclinicalQueueStats getQueueStats() {
        return new ParaclinicalQueueStats(
                orderRepository.count(),
                orderRepository.countByStatus(ParaclinicalOrderStatus.WAITING_PAYMENT),
                orderRepository.countByStatus(ParaclinicalOrderStatus.IN_PROGRESS),
                orderRepository.countByStatus(ParaclinicalOrderStatus.COMPLETED));
    }
}
