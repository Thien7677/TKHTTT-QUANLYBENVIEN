package com.saigonhealthcare.paraclinical;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.saigonhealthcare.common.domain.Doctor;
import com.saigonhealthcare.common.domain.Patient;
import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.model.PaymentStatus;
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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ParaclinicalWebSecurityAndUiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private VisitRepository visitRepository;

    @Autowired
    private ParaclinicalCatalogService catalogService;

    @Autowired
    private ParaclinicalOrderService orderService;

    @Autowired
    private ParaclinicalAttachmentService attachmentService;

    private ParaclinicalOrder pendingOrder;
    private ParaclinicalOrder inProgressOrder;
    private ParaclinicalOrder unpaidOrder;
    private ParaclinicalOrder completedOrder;
    private ParaclinicalAttachment attachment;

    @BeforeEach
    void setUp() {
        Patient patientA = patientRepository.save(new Patient("BN-0108", "Nguyễn A", "patient_a"));
        Patient patientB = patientRepository.save(new Patient("BN-0109", "Trần B", "patient_b"));
        Doctor doctor = doctorRepository.save(new Doctor("BS-01", "BS. Nguyễn A", "Nội tổng quát"));

        Visit visitA = visitRepository.save(new Visit("LK-00241", patientA, doctor, VisitStatus.IN_PROGRESS));
        Visit visitB = visitRepository.save(new Visit("LK-00242", patientB, doctor, VisitStatus.IN_PROGRESS));

        ParaclinicalServiceItem blood = catalogService.createService(new ParaclinicalServiceForm(
                "DV-CTM", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, ""));
        ParaclinicalServiceItem ultrasound = catalogService.createService(new ParaclinicalServiceForm(
                "DV-SA", "Siêu âm ổ bụng", "Siêu âm", new BigDecimal("180000"), true, ""));
        ParaclinicalServiceItem xray = catalogService.createService(new ParaclinicalServiceForm(
                "DV-XQ", "X-quang", "CĐHA", new BigDecimal("150000"), true, ""));

        pendingOrder = orderService.createOrder("CLS-0042", visitA.getId(), blood.getId(), PaymentStatus.PAID);
        inProgressOrder = orderService.createOrder("CLS-0043", visitA.getId(), ultrasound.getId(), PaymentStatus.PAID);
        orderService.receiveOrder(inProgressOrder.getId(), "tech_thien");

        unpaidOrder = orderService.createOrder("CLS-0044", visitB.getId(), xray.getId(), PaymentStatus.UNPAID);

        completedOrder = orderService.createOrder("CLS-0045", visitA.getId(), blood.getId(), PaymentStatus.PAID);
        orderService.receiveOrder(completedOrder.getId(), "tech_thien");
        orderService.completeOrder(completedOrder.getId(), new ParaclinicalResultForm("Kết quả bình thường", "OK", ""));
        attachment = attachmentService.storeAttachment(
                completedOrder.getId(),
                new MockMultipartFile("file", "ket-qua.pdf", "application/pdf", "%PDF-1.4 sample".getBytes()),
                "tech_thien");
    }

    @Test
    void shouldRenderQueuePageInVietnameseAndEnglishForTechnician() throws Exception {
        mockMvc.perform(get("/paraclinical").param("lang", "vi")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Danh sách chỉ định cận lâm sàng")))
                .andExpect(content().string(containsString("CLS-0042")))
                .andExpect(content().string(containsString("Tiếp nhận")))
                .andExpect(content().string(containsString("Nhập kết quả")))
                .andExpect(content().string(containsString("Chưa thu")))
                .andExpect(content().string(containsString("#0F2942")))
                .andExpect(content().string(containsString("#0D9488")));

        mockMvc.perform(get("/paraclinical").param("lang", "en")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Paraclinical Orders Queue")))
                .andExpect(content().string(containsString("Service Queue")));
    }

    @Test
    void shouldEnforceRoleRestrictionsOnParaclinicalEndpoints() throws Exception {
        mockMvc.perform(get("/paraclinical")
                        .with(user("patient_a").roles("PATIENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/paraclinical")
                        .with(user("pharm_hai").roles("PHARMACIST")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/paraclinical/services")
                        .with(csrf())
                        .with(user("doctor_thuan").roles("DOCTOR"))
                        .param("code", "DV-NEW")
                        .param("name", "Test")
                        .param("category", "Lab")
                        .param("price", "50000"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldHandleReceiveAndCompleteResultViaControllerWithPaymentGuard() throws Exception {
        mockMvc.perform(post("/paraclinical/orders/{id}/receive", unpaidOrder.getId())
                        .with(csrf())
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/paraclinical"));
        org.assertj.core.api.Assertions.assertThat(
                orderService.getRequiredOrder(unpaidOrder.getId()).getStatus())
                .isEqualTo(ParaclinicalOrderStatus.WAITING_PAYMENT);

        mockMvc.perform(post("/paraclinical/orders/{id}/receive", pendingOrder.getId())
                        .with(csrf())
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/paraclinical/orders/" + pendingOrder.getId()));
        org.assertj.core.api.Assertions.assertThat(
                orderService.getRequiredOrder(pendingOrder.getId()).getStatus())
                .isEqualTo(ParaclinicalOrderStatus.IN_PROGRESS);

        MockMultipartFile file = new MockMultipartFile(
                "attachmentFile", "sieu-am.png", "image/png", "png-data".getBytes());
        mockMvc.perform(multipart("/paraclinical/orders/{id}/complete", inProgressOrder.getId())
                        .file(file)
                        .param("resultText", "Gan mật bình thường")
                        .param("technicianNote", "Hình ảnh rõ nét")
                        .with(csrf())
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/paraclinical/orders/" + inProgressOrder.getId()));
        org.assertj.core.api.Assertions.assertThat(
                orderService.getRequiredOrder(inProgressOrder.getId()).getStatus())
                .isEqualTo(ParaclinicalOrderStatus.COMPLETED);
    }

    @Test
    void shouldEnforceAttachmentDownloadAuthorization() throws Exception {
        mockMvc.perform(get("/paraclinical/attachments/{id}", attachment.getId())
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("ket-qua.pdf")));

        mockMvc.perform(get("/paraclinical/attachments/{id}", attachment.getId())
                        .with(user("patient_a").roles("PATIENT")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/paraclinical/attachments/{id}", attachment.getId())
                        .with(user("patient_b").roles("PATIENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/paraclinical/attachments/{id}", attachment.getId())
                        .with(user("pharm_hai").roles("PHARMACIST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRenderServiceCatalogAndOrderDetailPages() throws Exception {
        mockMvc.perform(get("/paraclinical/services")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Danh mục dịch vụ cận lâm sàng")))
                .andExpect(content().string(containsString("Công thức máu")));

        String detailHtml = mockMvc.perform(get("/paraclinical/orders/{id}", inProgressOrder.getId())
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nhập kết quả dịch vụ")))
                .andExpect(content().string(containsString("Tiến độ lượt khám")))
                .andExpect(content().string(containsString("BS. Nguyễn A")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        int formStart = detailHtml.indexOf("id=\"resultEntryForm\"");
        org.assertj.core.api.Assertions.assertThat(formStart).isGreaterThan(-1);
        int formEnd = detailHtml.indexOf("</form>", formStart);
        String resultFormHtml = detailHtml.substring(formStart, formEnd);
        org.assertj.core.api.Assertions.assertThat(resultFormHtml).contains("name=\"_csrf\"");

        mockMvc.perform(get("/portal").with(user("doctor_thuan").roles("DOCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("doctor_thuan")));

        mockMvc.perform(get("/access-denied").with(user("patient_a").roles("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không có quyền truy cập")));

        mockMvc.perform(get("/paraclinical/results")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nhập kết quả cận lâm sàng")))
                .andExpect(content().string(containsString("CLS-0043")))
                .andExpect(content().string(containsString("CLS-0045")));

        mockMvc.perform(get("/paraclinical/results").param("lang", "en")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Paraclinical Result Entry")));

        mockMvc.perform(get("/paraclinical/services").param("lang", "en")
                        .with(user("tech_thien").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Paraclinical Service Catalog")));
    }
}
