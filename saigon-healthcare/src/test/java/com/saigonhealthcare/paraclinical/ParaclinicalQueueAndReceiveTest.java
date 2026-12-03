package com.saigonhealthcare.paraclinical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.saigonhealthcare.common.domain.Doctor;
import com.saigonhealthcare.common.domain.Patient;
import com.saigonhealthcare.common.domain.Visit;
import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.common.model.PaymentStatus;
import com.saigonhealthcare.common.model.VisitStatus;
import com.saigonhealthcare.common.repository.DoctorRepository;
import com.saigonhealthcare.common.repository.PatientRepository;
import com.saigonhealthcare.common.repository.VisitRepository;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalQueueStats;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalServiceForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrder;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalOrderStatus;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.service.ParaclinicalCatalogService;
import com.saigonhealthcare.paraclinical.service.ParaclinicalOrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ParaclinicalQueueAndReceiveTest {

    @Autowired
    private ParaclinicalOrderService orderService;

    @Autowired
    private ParaclinicalCatalogService catalogService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private VisitRepository visitRepository;

    private Visit visitA;
    private Visit visitB;
    private ParaclinicalServiceItem bloodTest;
    private ParaclinicalServiceItem ultrasound;

    @BeforeEach
    void setUp() {
        Patient patientA = patientRepository.save(new Patient("BN-0108", "Nguyễn A", "patient_a"));
        Patient patientB = patientRepository.save(new Patient("BN-0109", "Trần B", "patient_b"));
        Doctor doctor = doctorRepository.save(new Doctor("BS-01", "BS. Nguyễn A", "Nội tổng quát"));

        visitA = visitRepository.save(new Visit("LK-00241", patientA, doctor, VisitStatus.IN_PROGRESS));
        visitB = visitRepository.save(new Visit("LK-00242", patientB, doctor, VisitStatus.IN_PROGRESS));

        bloodTest = catalogService.createService(new ParaclinicalServiceForm(
                "DV-CTM", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, ""));
        ultrasound = catalogService.createService(new ParaclinicalServiceForm(
                "DV-SA", "Siêu âm ổ bụng", "Siêu âm", new BigDecimal("180000"), true, ""));
    }

    @Test
    void shouldRejectReceivingUnpaidOrderAtBackend() {
        ParaclinicalOrder unpaidOrder = orderService.createOrder("CLS-0044", visitB.getId(), ultrasound.getId(), PaymentStatus.UNPAID);

        assertThat(unpaidOrder.getStatus()).isEqualTo(ParaclinicalOrderStatus.WAITING_PAYMENT);
        assertThatThrownBy(() -> orderService.receiveOrder(unpaidOrder.getId(), "tech_thien"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("payment");
        assertThat(orderService.getRequiredOrder(unpaidOrder.getId()).getStatus())
                .isEqualTo(ParaclinicalOrderStatus.WAITING_PAYMENT);
    }

    @Test
    void shouldReceivePaidPendingOrderAndRejectDuplicateReceive() {
        ParaclinicalOrder paidOrder = orderService.createOrder("CLS-0042", visitA.getId(), bloodTest.getId(), PaymentStatus.PAID);
        assertThat(paidOrder.getStatus()).isEqualTo(ParaclinicalOrderStatus.PENDING);

        ParaclinicalOrder received = orderService.receiveOrder(paidOrder.getId(), "tech_thien");

        assertThat(received.getStatus()).isEqualTo(ParaclinicalOrderStatus.IN_PROGRESS);
        assertThat(received.getReceivedByUsername()).isEqualTo("tech_thien");
        assertThat(received.getReceivedAt()).isNotNull();

        assertThatThrownBy(() -> orderService.receiveOrder(paidOrder.getId(), "tech_thien"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldFilterQueueAndCalculateExactQueueStats() {
        orderService.createOrder("CLS-0042", visitA.getId(), bloodTest.getId(), PaymentStatus.PAID);
        ParaclinicalOrder inProgressOrder = orderService.createOrder("CLS-0043", visitA.getId(), ultrasound.getId(), PaymentStatus.PAID);
        orderService.receiveOrder(inProgressOrder.getId(), "tech_thien");
        orderService.createOrder("CLS-0044", visitB.getId(), ultrasound.getId(), PaymentStatus.UNPAID);

        ParaclinicalQueueStats stats = orderService.getQueueStats();
        assertThat(stats.totalOrders()).isEqualTo(3);
        assertThat(stats.waitingPaymentCount()).isEqualTo(1);
        assertThat(stats.inProgressCount()).isEqualTo(1);
        assertThat(stats.completedCount()).isEqualTo(0);

        List<ParaclinicalOrder> filtered = orderService.searchOrders(
                "Nguyễn A", ultrasound.getId(), ParaclinicalOrderStatus.IN_PROGRESS, PaymentStatus.PAID);
        assertThat(filtered).hasSize(1);
        assertThat(filtered.getFirst().getOrderCode()).isEqualTo("CLS-0043");
    }
}
