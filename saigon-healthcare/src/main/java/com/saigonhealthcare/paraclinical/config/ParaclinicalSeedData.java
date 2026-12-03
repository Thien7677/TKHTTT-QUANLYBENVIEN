package com.saigonhealthcare.paraclinical.config;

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
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.service.ParaclinicalCatalogService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalOrderService;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Seeds sample paraclinical data matching Reference Figures 8.8 & 8.9 for local demo runs.
 */
@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class ParaclinicalSeedData {

    @Bean
    CommandLineRunner initParaclinicalDemoData(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            VisitRepository visitRepository,
            ParaclinicalCatalogService catalogService,
            ParaclinicalOrderService orderService) {
        return args -> {
            if (!catalogService.searchServices(null, null).isEmpty()
                    || !patientRepository.findAll().isEmpty()) {
                return;
            }

            Patient pA = patientRepository.save(new Patient("BN-0108", "Nguyễn A", "patient_a"));
            Patient pB = patientRepository.save(new Patient("BN-0109", "Trần B", "patient_b"));
            Patient pC = patientRepository.save(new Patient("BN-0110", "Lê C", "patient_c"));
            Doctor doctor = doctorRepository.save(new Doctor("BS-01", "BS. Nguyễn A", "Nội tổng quát"));

            Visit visitA = visitRepository.save(new Visit("LK-00241", pA, doctor, VisitStatus.IN_PROGRESS));
            Visit visitB = visitRepository.save(new Visit("LK-00242", pB, doctor, VisitStatus.IN_PROGRESS));
            Visit visitC = visitRepository.save(new Visit("LK-00243", pC, doctor, VisitStatus.IN_PROGRESS));

            ParaclinicalServiceItem ctm = catalogService.createService(new ParaclinicalServiceForm(
                    "DV-CTM", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, "Tổng phân tích tế bào máu"));
            ParaclinicalServiceItem sieuAm = catalogService.createService(new ParaclinicalServiceForm(
                    "DV-SA", "Siêu âm ổ bụng", "Siêu âm", new BigDecimal("180000"), true, "Siêu âm tổng quát ổ bụng"));
            ParaclinicalServiceItem xQuang = catalogService.createService(new ParaclinicalServiceForm(
                    "DV-XQ", "X-quang", "Chẩn đoán hình ảnh", new BigDecimal("150000"), true, "Chụp X-quang kỹ thuật số"));
            ParaclinicalServiceItem xetNghiem = catalogService.createService(new ParaclinicalServiceForm(
                    "DV-XN", "Xét nghiệm", "Xét nghiệm", new BigDecimal("120000"), true, "Xét nghiệm sinh hóa cơ bản"));

            orderService.createOrder("CLS-0042", visitA.getId(), ctm.getId(), PaymentStatus.PAID);
            ParaclinicalOrder cls43 = orderService.createOrder("CLS-0043", visitA.getId(), sieuAm.getId(), PaymentStatus.PAID);
            orderService.receiveOrder(cls43.getId(), "tech_thien");

            orderService.createOrder("CLS-0044", visitB.getId(), xQuang.getId(), PaymentStatus.UNPAID);

            ParaclinicalOrder cls45 = orderService.createOrder("CLS-0045", visitC.getId(), xetNghiem.getId(), PaymentStatus.PAID);
            orderService.receiveOrder(cls45.getId(), "tech_thien");
            orderService.completeOrder(
                    cls45.getId(),
                    new ParaclinicalResultForm("Các chỉ số sinh hóa trong giới hạn bình thường.", "Đạt tiêu chuẩn.", ""));
        };
    }
}
