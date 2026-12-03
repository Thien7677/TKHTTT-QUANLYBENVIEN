package com.saigonhealthcare.paraclinical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.saigonhealthcare.common.domain.Doctor;
import com.saigonhealthcare.common.domain.Patient;
import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.PaymentStatus;
import com.saigonhealthcare.common.model.Role;
import com.saigonhealthcare.common.model.VisitStatus;
import com.saigonhealthcare.common.repository.DoctorRepository;
import com.saigonhealthcare.common.repository.PatientRepository;
import com.saigonhealthcare.common.repository.VisitRepository;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalResultForm;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalServiceForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalAttachment;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrderStatus;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.service.ParaclinicalAttachmentService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalCatalogService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalOrderService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ParaclinicalResultAndAttachmentTest {

    @Autowired
    private ParaclinicalOrderService orderService;

    @Autowired
    private ParaclinicalCatalogService catalogService;

    @Autowired
    private ParaclinicalAttachmentService attachmentService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private VisitRepository visitRepository;

    private Visit visit;
    private ParaclinicalServiceItem bloodTest;
    private ParaclinicalServiceItem ultrasound;
    private ParaclinicalOrder bloodOrder;
    private ParaclinicalOrder ultrasoundOrder;

    @BeforeEach
    void setUp() {
        Patient patient = patientRepository.save(new Patient("BN-0108", "Nguyễn A", "patient_a"));
        Doctor doctor = doctorRepository.save(new Doctor("BS-01", "BS. Nguyễn A", "Nội tổng quát"));
        visit = visitRepository.save(new Visit("LK-00241", patient, doctor, VisitStatus.IN_PROGRESS));

        bloodTest = catalogService.createService(new ParaclinicalServiceForm(
                "DV-CTM", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, ""));
        ultrasound = catalogService.createService(new ParaclinicalServiceForm(
                "DV-SA", "Siêu âm ổ bụng", "Siêu âm", new BigDecimal("180000"), true, ""));

        bloodOrder = orderService.createOrder("CLS-0042", visit.getId(), bloodTest.getId(), PaymentStatus.PAID);
        ultrasoundOrder = orderService.createOrder("CLS-0043", visit.getId(), ultrasound.getId(), PaymentStatus.PAID);

        orderService.receiveOrder(bloodOrder.getId(), "tech_thien");
        orderService.receiveOrder(ultrasoundOrder.getId(), "tech_thien");
    }

    @Test
    void shouldSaveDraftWithoutCompletingOrder() {
        ParaclinicalResultForm draft = new ParaclinicalResultForm("WBC 7.2, RBC 4.8", "Đang kiểm tra lại tiểu cầu", "");

        ParaclinicalOrder saved = orderService.saveDraftResult(bloodOrder.getId(), draft);

        assertThat(saved.getStatus()).isEqualTo(ParaclinicalOrderStatus.IN_PROGRESS);
        assertThat(saved.getResultText()).isEqualTo("WBC 7.2, RBC 4.8");
        assertThat(visitRepository.findById(visit.getId()).orElseThrow().getStatus())
                .isEqualTo(VisitStatus.WAITING_PARACLINICAL);
    }

    @Test
    void shouldTransitionVisitToWaitingConclusionOnlyWhenAllOrdersCompleted() {
        orderService.completeOrder(
                bloodOrder.getId(),
                new ParaclinicalResultForm("Chỉ số huyết học bình thường", "Đạt chuẩn", ""));

        assertThat(orderService.getRequiredOrder(bloodOrder.getId()).getStatus())
                .isEqualTo(ParaclinicalOrderStatus.COMPLETED);
        assertThat(visitRepository.findById(visit.getId()).orElseThrow().getStatus())
                .isEqualTo(VisitStatus.WAITING_PARACLINICAL);

        orderService.completeOrder(
                ultrasoundOrder.getId(),
                new ParaclinicalResultForm("Gan mật bình thường, không dịch ổ bụng", "Ổn định", ""));

        assertThat(visitRepository.findById(visit.getId()).orElseThrow().getStatus())
                .isEqualTo(VisitStatus.WAITING_CONCLUSION);
    }

    @Test
    void shouldRejectCompletionWhenResultTextIsBlank() {
        assertThatThrownBy(() -> orderService.completeOrder(
                bloodOrder.getId(),
                new ParaclinicalResultForm("   ", "Ghi chú", "")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Result");
    }

    @Test
    void shouldRevertVisitStatusWhenSupplementaryOrderAddedAndSupportCorrectionBeforeConclusion() {
        orderService.completeOrder(bloodOrder.getId(), new ParaclinicalResultForm("Bình thường", "OK", ""));
        orderService.completeOrder(ultrasoundOrder.getId(), new ParaclinicalResultForm("Bình thường", "OK", ""));
        assertThat(visitRepository.findById(visit.getId()).orElseThrow().getStatus())
                .isEqualTo(VisitStatus.WAITING_CONCLUSION);

        // Doctor issues a supplementary order
        ParaclinicalServiceItem xray = catalogService.createService(new ParaclinicalServiceForm(
                "DV-XQ", "X-quang ngực", "CĐHA", new BigDecimal("150000"), true, ""));
        ParaclinicalOrder supplementary = orderService.createOrder("CLS-0099", visit.getId(), xray.getId(), PaymentStatus.PAID);
        assertThat(visitRepository.findById(visit.getId()).orElseThrow().getStatus())
                .isEqualTo(VisitStatus.WAITING_PARACLINICAL);

        // Technician corrects an earlier completed result before visit is finalized
        ParaclinicalOrder corrected = orderService.correctCompletedResult(
                ultrasoundOrder.getId(),
                new ParaclinicalResultForm("Sỏi nhỏ túi mật 4mm", "Đã đối chiếu lại hình ảnh", "Nhập sót kích thước sỏi"));
        assertThat(corrected.getResultText()).contains("Sỏi nhỏ túi mật");
        assertThat(corrected.getCorrectionReason()).isEqualTo("Nhập sót kích thước sỏi");

        // Once visit is fully completed by doctor, corrections are blocked
        orderService.receiveOrder(supplementary.getId(), "tech_thien");
        orderService.completeOrder(supplementary.getId(), new ParaclinicalResultForm("Phổi sáng", "OK", ""));
        visit.setStatus(VisitStatus.COMPLETED);
        visitRepository.save(visit);

        assertThatThrownBy(() -> orderService.correctCompletedResult(
                ultrasoundOrder.getId(),
                new ParaclinicalResultForm("Sửa sau kết luận", "Note", "Lý do")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldStoreValidAttachmentRejectInvalidFilesAndEnforceDownloadAccess() {
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "sieu-am-bung.pdf", "application/pdf", "%PDF-1.4 test content".getBytes());
        ParaclinicalAttachment saved = attachmentService.storeAttachment(ultrasoundOrder.getId(), validPdf, "tech_thien");

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getOriginalFileName()).isEqualTo("sieu-am-bung.pdf");
        assertThat(attachmentService.loadAttachmentBytes(saved.getId(), "tech_thien", Role.TECHNICIAN)).isNotEmpty();
        assertThat(attachmentService.loadAttachmentBytes(saved.getId(), "doctor_thuan", Role.DOCTOR)).isNotEmpty();
        assertThat(attachmentService.loadAttachmentBytes(saved.getId(), "patient_a", Role.PATIENT)).isNotEmpty();

        assertThatThrownBy(() -> attachmentService.loadAttachmentBytes(saved.getId(), "patient_other", Role.PATIENT))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> attachmentService.loadAttachmentBytes(saved.getId(), "pharm_hai", Role.PHARMACIST))
                .isInstanceOf(AccessDeniedException.class);

        MockMultipartFile invalidExe = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ".getBytes());
        assertThatThrownBy(() -> attachmentService.storeAttachment(ultrasoundOrder.getId(), invalidExe, "tech_thien"))
                .isInstanceOf(BusinessException.class);

        MockMultipartFile traversal = new MockMultipartFile(
                "file", "../../secret.pdf", "application/pdf", "%PDF".getBytes());
        assertThatThrownBy(() -> attachmentService.storeAttachment(ultrasoundOrder.getId(), traversal, "tech_thien"))
                .isInstanceOf(BusinessException.class);
    }
}
