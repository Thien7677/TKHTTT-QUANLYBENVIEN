package com.saigonhealthcare.common.repository;

import com.saigonhealthcare.common.domain.Patient;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByCode(String code);
    Optional<Patient> findByUsername(String username);
}
