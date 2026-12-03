package com.saigonhealthcare.common.repository;

import com.saigonhealthcare.common.domain.Doctor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByCode(String code);
}
