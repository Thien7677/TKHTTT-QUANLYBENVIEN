package com.saigonhealthcare.common.service;

import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.VisitStatus;
import com.saigonhealthcare.common.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared service contract for Visit state transitions across Clinical and Paraclinical modules.
 */
@Service
@Transactional
public class VisitService {

    private final VisitRepository visitRepository;

    public VisitService(VisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    @Transactional(readOnly = true)
    public Visit getRequiredVisit(Long visitId) {
        return visitRepository.findById(visitId)
                .orElseThrow(() -> new BusinessException("Visit not found: " + visitId));
    }

    public Visit updateStatus(Long visitId, VisitStatus newStatus) {
        Visit visit = getRequiredVisit(visitId);
        visit.setStatus(newStatus);
        return visitRepository.save(visit);
    }
}
