package com.saigonhealthcare.paraclinical.repository;

import com.saigonhealthcare.common.model.PaymentStatus;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrderStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParaclinicalOrderRepository extends JpaRepository<ParaclinicalOrder, Long> {

    Optional<ParaclinicalOrder> findByOrderCode(String orderCode);

    @Query("""
            SELECT o FROM ParaclinicalOrder o
            JOIN FETCH o.visit v
            JOIN FETCH v.patient p
            JOIN FETCH v.doctor d
            JOIN FETCH o.serviceItem s
            WHERE o.id = :id
            """)
    Optional<ParaclinicalOrder> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT o FROM ParaclinicalOrder o
            JOIN FETCH o.visit v
            JOIN FETCH v.patient p
            JOIN FETCH v.doctor d
            JOIN FETCH o.serviceItem s
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:serviceId IS NULL OR s.id = :serviceId)
              AND (:status IS NULL OR o.status = :status)
              AND (:paymentStatus IS NULL OR o.paymentStatus = :paymentStatus)
            ORDER BY o.createdAt ASC, o.id ASC
            """)
    List<ParaclinicalOrder> searchQueue(
            @Param("keyword") String keyword,
            @Param("serviceId") Long serviceId,
            @Param("status") ParaclinicalOrderStatus status,
            @Param("paymentStatus") PaymentStatus paymentStatus);

    @Query("""
            SELECT o FROM ParaclinicalOrder o
            JOIN FETCH o.serviceItem s
            WHERE o.visit.id = :visitId
            ORDER BY o.id ASC
            """)
    List<ParaclinicalOrder> findByVisitIdWithService(@Param("visitId") Long visitId);

    long countByStatus(ParaclinicalOrderStatus status);
}
