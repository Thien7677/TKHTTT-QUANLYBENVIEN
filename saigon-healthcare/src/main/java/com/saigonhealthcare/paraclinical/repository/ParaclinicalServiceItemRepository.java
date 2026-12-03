package com.saigonhealthcare.paraclinical.repository;

import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParaclinicalServiceItemRepository extends JpaRepository<ParaclinicalServiceItem, Long> {

    Optional<ParaclinicalServiceItem> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("""
            SELECT s FROM ParaclinicalServiceItem s
            WHERE (:keyword IS NULL OR :keyword = ''
                OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.category) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:active IS NULL OR s.active = :active)
            ORDER BY s.name ASC
            """)
    List<ParaclinicalServiceItem> search(
            @Param("keyword") String keyword,
            @Param("active") Boolean active);
}
