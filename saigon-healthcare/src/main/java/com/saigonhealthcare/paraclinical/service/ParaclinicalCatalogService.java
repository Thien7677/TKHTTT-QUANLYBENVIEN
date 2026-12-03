package com.saigonhealthcare.paraclinical.service;

import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalServiceForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.repository.ParaclinicalServiceItemRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the catalog and pricing of paraclinical services (UC-CLS).
 */
@Service
@Transactional
public class ParaclinicalCatalogService {

    private final ParaclinicalServiceItemRepository serviceRepository;

    public ParaclinicalCatalogService(ParaclinicalServiceItemRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    public ParaclinicalServiceItem createService(ParaclinicalServiceForm form) {
        validateForm(form, null);
        ParaclinicalServiceItem item = new ParaclinicalServiceItem(
                form.getCode().trim(),
                form.getName().trim(),
                form.getCategory().trim(),
                form.getPrice(),
                form.isActive(),
                normalizeDescription(form.getDescription()));
        return serviceRepository.save(item);
    }

    public ParaclinicalServiceItem updateService(Long id, ParaclinicalServiceForm form) {
        ParaclinicalServiceItem existing = getRequiredService(id);
        validateForm(form, id);
        existing.setCode(form.getCode().trim());
        existing.setName(form.getName().trim());
        existing.setCategory(form.getCategory().trim());
        existing.setPrice(form.getPrice());
        existing.setActive(form.isActive());
        existing.setDescription(normalizeDescription(form.getDescription()));
        return serviceRepository.save(existing);
    }

    @Transactional(readOnly = true)
    public ParaclinicalServiceItem getRequiredService(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Paraclinical service not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<ParaclinicalServiceItem> searchServices(String keyword, Boolean active) {
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return serviceRepository.search(normalizedKeyword, active);
    }

    @Transactional(readOnly = true)
    public List<ParaclinicalServiceItem> findAllActive() {
        return serviceRepository.search(null, true);
    }

    private void validateForm(ParaclinicalServiceForm form, Long currentId) {
        if (form == null || form.getCode() == null || form.getCode().isBlank()) {
            throw new BusinessException("Service code is required");
        }
        if (form.getName() == null || form.getName().isBlank()) {
            throw new BusinessException("Service name is required");
        }
        if (form.getCategory() == null || form.getCategory().isBlank()) {
            throw new BusinessException("Service category is required");
        }
        if (form.getPrice() == null || form.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Service price must be zero or positive");
        }
        String trimmedCode = form.getCode().trim();
        boolean duplicate = currentId == null
                ? serviceRepository.findByCodeIgnoreCase(trimmedCode).isPresent()
                : serviceRepository.existsByCodeIgnoreCaseAndIdNot(trimmedCode, currentId);
        if (duplicate) {
            throw new BusinessException("Service code already exists: " + trimmedCode);
        }
    }

    private String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }
}
