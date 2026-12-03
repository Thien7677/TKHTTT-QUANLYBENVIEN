package com.saigonhealthcare.paraclinical.controller;

import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.PaymentStatus;
import com.saigonhealthcare.common.model.Role;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalResultForm;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalServiceForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalAttachment;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrderStatus;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.service.ParaclinicalAttachmentService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalCatalogService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalOrderService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Spring MVC Controller handling UC-CLS pages: Queue, Result Entry, Attachments, and Service Catalog.
 */
@Controller
public class ParaclinicalController {

    private static final int PAGE_SIZE = 10;

    private final ParaclinicalOrderService orderService;
    private final ParaclinicalCatalogService catalogService;
    private final ParaclinicalAttachmentService attachmentService;

    public ParaclinicalController(
            ParaclinicalOrderService orderService,
            ParaclinicalCatalogService catalogService,
            ParaclinicalAttachmentService attachmentService) {
        this.orderService = orderService;
        this.catalogService = catalogService;
        this.attachmentService = attachmentService;
    }

    @GetMapping("/")
    public String root(Authentication authentication) {
        if (authentication == null) {
            return "redirect:/login";
        }
        Role role = extractRole(authentication);
        if (role == Role.TECHNICIAN || role == Role.ADMIN) {
            return "redirect:/paraclinical";
        }
        return "redirect:/portal";
    }

    @GetMapping("/portal")
    public String portal(Model model, Authentication authentication) {
        addUserAttributes(model, authentication);
        return "auth/portal";
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "error/403";
    }

    @GetMapping("/paraclinical")
    public String queue(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) ParaclinicalOrderStatus status,
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @RequestParam(defaultValue = "0") int page,
            Model model,
            Authentication authentication) {

        List<ParaclinicalOrder> allMatching = orderService.searchOrders(keyword, serviceId, status, paymentStatus);
        int safePage = Math.max(0, page);
        int totalPages = Math.max(1, (int) Math.ceil((double) allMatching.size() / PAGE_SIZE));
        if (safePage >= totalPages) {
            safePage = totalPages - 1;
        }
        int fromIndex = safePage * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, allMatching.size());
        List<ParaclinicalOrder> pageOrders = fromIndex < toIndex
                ? allMatching.subList(fromIndex, toIndex)
                : List.of();

        model.addAttribute("activeNav", "paraclinical");
        model.addAttribute("stats", orderService.getQueueStats());
        model.addAttribute("orders", pageOrders);
        model.addAttribute("totalMatching", allMatching.size());
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("services", catalogService.searchServices(null, null));
        model.addAttribute("statuses", ParaclinicalOrderStatus.values());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedServiceId", serviceId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPaymentStatus", paymentStatus);
        addUserAttributes(model, authentication);
        return "paraclinical/queue";
    }

    @PostMapping("/paraclinical/orders/{id}/receive")
    public String receiveOrder(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            orderService.receiveOrder(id, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã tiếp nhận chỉ định thành công.");
            return "redirect:/paraclinical/orders/" + id;
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/paraclinical";
        }
    }

    @GetMapping("/paraclinical/results")
    public String resultsWorkspace(
            @RequestParam(required = false) String keyword,
            Model model,
            Authentication authentication) {
        List<ParaclinicalOrder> inProgressOrders = orderService.searchOrders(
                keyword, null, ParaclinicalOrderStatus.IN_PROGRESS, PaymentStatus.PAID);
        List<ParaclinicalOrder> completedOrders = orderService.searchOrders(
                keyword, null, ParaclinicalOrderStatus.COMPLETED, PaymentStatus.PAID);

        model.addAttribute("activeNav", "results");
        model.addAttribute("inProgressOrders", inProgressOrders);
        model.addAttribute("completedOrders", completedOrders);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        addUserAttributes(model, authentication);
        return "paraclinical/results";
    }

    @GetMapping("/paraclinical/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, Authentication authentication) {
        ParaclinicalOrder order = orderService.getRequiredOrder(id);
        List<ParaclinicalOrder> visitOrders = orderService.findVisitOrders(order.getVisit().getId());
        List<ParaclinicalAttachment> attachments = attachmentService.findByOrderId(id);

        ParaclinicalResultForm form = new ParaclinicalResultForm(
                order.getResultText(), order.getTechnicianNote(), order.getCorrectionReason());

        model.addAttribute("activeNav", "paraclinical");
        model.addAttribute("order", order);
        model.addAttribute("visitOrders", visitOrders);
        model.addAttribute("attachments", attachments);
        model.addAttribute("resultForm", form);
        addUserAttributes(model, authentication);
        return "paraclinical/order-detail";
    }

    @PostMapping("/paraclinical/orders/{id}/save-draft")
    public String saveDraft(
            @PathVariable Long id,
            @ModelAttribute ParaclinicalResultForm resultForm,
            @RequestParam(value = "attachmentFile", required = false) MultipartFile attachmentFile,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            orderService.saveDraftResult(id, resultForm);
            storeOptionalAttachment(id, attachmentFile, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu tạm kết quả.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/paraclinical/orders/" + id;
    }

    @PostMapping("/paraclinical/orders/{id}/complete")
    public String completeOrder(
            @PathVariable Long id,
            @ModelAttribute ParaclinicalResultForm resultForm,
            @RequestParam(value = "attachmentFile", required = false) MultipartFile attachmentFile,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            storeOptionalAttachment(id, attachmentFile, authentication.getName());
            orderService.completeOrder(id, resultForm);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hoàn tất dịch vụ cận lâm sàng.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/paraclinical/orders/" + id;
    }

    @PostMapping("/paraclinical/orders/{id}/correct")
    public String correctResult(
            @PathVariable Long id,
            @ModelAttribute ParaclinicalResultForm resultForm,
            @RequestParam(value = "attachmentFile", required = false) MultipartFile attachmentFile,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            storeOptionalAttachment(id, attachmentFile, authentication.getName());
            orderService.correctCompletedResult(id, resultForm);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật điều chỉnh kết quả.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/paraclinical/orders/" + id;
    }

    @GetMapping("/paraclinical/attachments/{id}")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long id,
            Authentication authentication) {
        Role role = extractRole(authentication);
        ParaclinicalAttachment attachment = attachmentService.getAuthorizedAttachment(
                id, authentication.getName(), role);
        byte[] content = attachmentService.loadAttachmentBytes(id, authentication.getName(), role);

        ContentDisposition disposition = ContentDisposition.inline()
                .filename(attachment.getOriginalFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(attachment.getContentType()))
                .body(content);
    }

    @GetMapping("/paraclinical/services")
    public String listServices(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long editId,
            Model model,
            Authentication authentication) {
        List<ParaclinicalServiceItem> services = catalogService.searchServices(keyword, active);
        ParaclinicalServiceForm form = new ParaclinicalServiceForm();
        if (editId != null) {
            ParaclinicalServiceItem target = catalogService.getRequiredService(editId);
            form = new ParaclinicalServiceForm(
                    target.getCode(),
                    target.getName(),
                    target.getCategory(),
                    target.getPrice(),
                    target.isActive(),
                    target.getDescription());
        }

        model.addAttribute("activeNav", "services");
        model.addAttribute("services", services);
        model.addAttribute("serviceForm", form);
        model.addAttribute("editId", editId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedActive", active);
        addUserAttributes(model, authentication);
        return "paraclinical/services";
    }

    @PostMapping("/paraclinical/services")
    public String createService(
            @Valid @ModelAttribute("serviceForm") ParaclinicalServiceForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng kiểm tra đầy đủ thông tin dịch vụ hợp lệ.");
            return "redirect:/paraclinical/services";
        }
        try {
            catalogService.createService(form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm dịch vụ mới.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/paraclinical/services";
    }

    @PostMapping("/paraclinical/services/{id}")
    public String updateService(
            @PathVariable Long id,
            @Valid @ModelAttribute("serviceForm") ParaclinicalServiceForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Thông tin cập nhật dịch vụ chưa hợp lệ.");
            return "redirect:/paraclinical/services?editId=" + id;
        }
        try {
            catalogService.updateService(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật dịch vụ.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/paraclinical/services";
    }

    private void storeOptionalAttachment(Long orderId, MultipartFile file, String username) {
        if (file != null && !file.isEmpty()) {
            attachmentService.storeAttachment(orderId, file, username);
        }
    }

    private void addUserAttributes(Model model, Authentication authentication) {
        if (authentication != null) {
            model.addAttribute("currentUsername", authentication.getName());
            model.addAttribute("currentRole", extractRole(authentication).name());
        }
    }

    private Role extractRole(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Unauthenticated");
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                return Role.valueOf(name.substring("ROLE_".length()));
            }
        }
        throw new AccessDeniedException("User role not found");
    }
}
