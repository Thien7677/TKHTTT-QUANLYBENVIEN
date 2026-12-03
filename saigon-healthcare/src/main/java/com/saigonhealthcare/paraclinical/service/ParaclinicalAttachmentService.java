package com.saigonhealthcare.paraclinical.service;

import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.Role;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalAttachment;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.repository.ParaclinicalAttachmentRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Handles secure upload, validation, and role-checked retrieval of paraclinical attachments.
 */
@Service
@Transactional
public class ParaclinicalAttachmentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".png", ".jpg", ".jpeg");

    private final ParaclinicalAttachmentRepository attachmentRepository;
    private final ParaclinicalOrderService orderService;
    private final Path uploadRoot;

    public ParaclinicalAttachmentService(
            ParaclinicalAttachmentRepository attachmentRepository,
            ParaclinicalOrderService orderService,
            @Value("${app.upload.paraclinical-dir:uploads/paraclinical}") String uploadDir) {
        this.attachmentRepository = attachmentRepository;
        this.orderService = orderService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public ParaclinicalAttachment storeAttachment(Long orderId, MultipartFile file, String uploaderUsername) {
        ParaclinicalOrder order = orderService.getRequiredOrder(orderId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Attachment file must not be empty");
        }
        String originalName = validateFileName(file.getOriginalFilename());
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Unsupported file type. Allowed: .pdf, .png, .jpg, .jpeg");
        }

        String storedName = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(uploadRoot);
            Path target = uploadRoot.resolve(storedName).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new BusinessException("Invalid upload path");
            }
            Files.write(target, file.getBytes());
        } catch (IOException ex) {
            throw new BusinessException("Failed to store attachment: " + ex.getMessage());
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        ParaclinicalAttachment attachment = new ParaclinicalAttachment(
                order, originalName, storedName, contentType, file.getSize(), uploaderUsername);
        return attachmentRepository.save(attachment);
    }

    @Transactional(readOnly = true)
    public List<ParaclinicalAttachment> findByOrderId(Long orderId) {
        return attachmentRepository.findByOrderIdOrderByUploadedAtDesc(orderId);
    }

    @Transactional(readOnly = true)
    public ParaclinicalAttachment getAuthorizedAttachment(Long attachmentId, String username, Role role) {
        ParaclinicalAttachment attachment = attachmentRepository.findDetailedById(attachmentId)
                .orElseThrow(() -> new BusinessException("Attachment not found: " + attachmentId));
        if (!canAccess(attachment, username, role)) {
            throw new AccessDeniedException("User is not authorized to access this paraclinical attachment");
        }
        return attachment;
    }

    @Transactional(readOnly = true)
    public byte[] loadAttachmentBytes(Long attachmentId, String username, Role role) {
        ParaclinicalAttachment attachment = getAuthorizedAttachment(attachmentId, username, role);
        Path target = uploadRoot.resolve(attachment.getStoredFileName()).normalize();
        if (!target.startsWith(uploadRoot) || !Files.exists(target)) {
            throw new BusinessException("Attachment file is missing on storage");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new BusinessException("Unable to read attachment file");
        }
    }

    private boolean canAccess(ParaclinicalAttachment attachment, String username, Role role) {
        if (role == Role.ADMIN || role == Role.TECHNICIAN || role == Role.DOCTOR) {
            return true;
        }
        if (role == Role.PATIENT && username != null) {
            String ownerUsername = attachment.getOrder().getVisit().getPatient().getUsername();
            return username.equalsIgnoreCase(ownerUsername);
        }
        return false;
    }

    private String validateFileName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new BusinessException("Attachment filename is required");
        }
        if (rawName.contains("..") || rawName.contains("/") || rawName.contains("\\")) {
            throw new BusinessException("Invalid filename path characters");
        }
        return rawName.trim();
    }

    private String extractExtension(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx < 0) {
            return "";
        }
        return filename.substring(dotIdx).toLowerCase(Locale.ROOT);
    }
}
