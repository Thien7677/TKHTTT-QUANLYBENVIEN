package com.saigonhealthcare.paraclinical.repository;

import com.saigonhealthcare.paraclinical.entity.ParaclinicalAttachment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParaclinicalAttachmentRepository extends JpaRepository<ParaclinicalAttachment, Long> {

    List<ParaclinicalAttachment> findByOrderIdOrderByUploadedAtDesc(Long orderId);

    @Query("""
            SELECT a FROM ParaclinicalAttachment a
            JOIN FETCH a.order o
            JOIN FETCH o.visit v
            JOIN FETCH v.patient p
            WHERE a.id = :id
            """)
    Optional<ParaclinicalAttachment> findDetailedById(@Param("id") Long id);
}
