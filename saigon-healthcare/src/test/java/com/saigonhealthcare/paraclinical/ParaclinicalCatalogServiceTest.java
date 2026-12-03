package com.saigonhealthcare.paraclinical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.saigonhealthcare.common.exception.BusinessException;
import com.saigonhealthcare.paraclinical.dto.ParaclinicalServiceForm;
import com.saigonhealthcare.paraclinical.entity.ParaclinicalServiceItem;
import com.saigonhealthcare.paraclinical.service.ParaclinicalCatalogService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ParaclinicalCatalogServiceTest {

    @Autowired
    private ParaclinicalCatalogService catalogService;

    @Test
    void shouldCreateActiveParaclinicalServiceWhenValid() {
        ParaclinicalServiceForm form = new ParaclinicalServiceForm(
                "DV-XQ01", "X-quang ngực thẳng", "Chẩn đoán hình ảnh", new BigDecimal("150000"), true, "Chụp X-quang chuẩn");

        ParaclinicalServiceItem saved = catalogService.createService(form);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCode()).isEqualTo("DV-XQ01");
        assertThat(saved.getName()).isEqualTo("X-quang ngực thẳng");
        assertThat(saved.getPrice()).isEqualByComparingTo("150000");
        assertThat(saved.isActive()).isTrue();
    }

    @Test
    void shouldRejectDuplicateServiceCodeAndNegativePrice() {
        catalogService.createService(new ParaclinicalServiceForm(
                "DV-CTM", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, ""));

        assertThatThrownBy(() -> catalogService.createService(new ParaclinicalServiceForm(
                "DV-CTM", "Công thức máu mới", "Xét nghiệm", new BigDecimal("100000"), true, "")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("DV-CTM");

        assertThatThrownBy(() -> catalogService.createService(new ParaclinicalServiceForm(
                "DV-NEG", "Dịch vụ giá âm", "Khác", new BigDecimal("-1000"), true, "")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldUpdateServicePriceAndToggleActiveStatus() {
        ParaclinicalServiceItem created = catalogService.createService(new ParaclinicalServiceForm(
                "DV-SA01", "Siêu âm ổ bụng", "Siêu âm", new BigDecimal("180000"), true, ""));

        ParaclinicalServiceItem updated = catalogService.updateService(
                created.getId(),
                new ParaclinicalServiceForm("DV-SA01", "Siêu âm ổ bụng tổng quát", "Siêu âm", new BigDecimal("220000"), false, "Đã điều chỉnh giá"));

        assertThat(updated.getName()).isEqualTo("Siêu âm ổ bụng tổng quát");
        assertThat(updated.getPrice()).isEqualByComparingTo("220000");
        assertThat(updated.isActive()).isFalse();
    }

    @Test
    void shouldSearchServicesByKeywordAndActiveFlag() {
        catalogService.createService(new ParaclinicalServiceForm(
                "DV-A1", "Công thức máu", "Xét nghiệm", new BigDecimal("90000"), true, ""));
        catalogService.createService(new ParaclinicalServiceForm(
                "DV-A2", "Sinh hóa máu", "Xét nghiệm", new BigDecimal("120000"), false, ""));

        List<ParaclinicalServiceItem> activeBloodTests = catalogService.searchServices("máu", true);

        assertThat(activeBloodTests).hasSize(1);
        assertThat(activeBloodTests.getFirst().getCode()).isEqualTo("DV-A1");
    }
}
