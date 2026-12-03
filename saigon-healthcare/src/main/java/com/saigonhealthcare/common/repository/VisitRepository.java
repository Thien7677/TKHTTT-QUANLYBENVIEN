package com.saigonhealthcare.common.repository;

import com.saigonhealthcare.common.domain.Visit;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitRepository extends JpaRepository<Visit, Long> {
    Optional<Visit> findByVisitCode(String visitCode);
}
