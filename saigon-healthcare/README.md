# SaiGon HealthCare — Phân hệ Cận lâm sàng (`UC-CLS`)

Khung đồ án Spring Boot MVC (Java 21 LTS, Thymeleaf, Bootstrap 5, Spring Data JPA, Spring Security) được khởi tạo sẵn cho phần việc của **Thiện** (Quản lý Cận lâm sàng & Đầu mối kiểm thử).

## 1. Cách chạy kiểm thử tự động (TDD)
Trong thư mục `saigon-healthcare`:
```powershell
.\mvnw.cmd clean test
```

## 2. Cách chạy ứng dụng web trên localhost
```powershell
.\mvnw.cmd spring-boot:run
```
Mở trình duyệt tại: `http://localhost:8080/login`

- **Tài khoản Kỹ thuật viên CLS (Thiện):** `tech_thien` / `123456`
- **Tài khoản Quản trị viên (Linh):** `admin_linh` / `123456`
- **Tài khoản Bác sĩ (Thuận):** `doctor_thuan` / `123456`
- **Tài khoản Bệnh nhân (Tú):** `patient_a` / `123456`

Mặc định chạy bằng H2 in-memory kèm dữ liệu mẫu khớp Hình 8.8 & 8.9. Khi chạy với SQL Server (`SaiGonHealthCareDB`):
```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=sqlserver
```

## 3. Cấu trúc chính phần của Thiện (khi ghép vào repo của Linh ở M2/M3)
- `src/main/java/com/saigonhealthcare/paraclinical/`:
  - `entity/`: `ParaclinicalServiceItem`, `ParaclinicalOrder`, `ParaclinicalAttachment`, `ParaclinicalOrderStatus`
  - `repository/`: `ParaclinicalServiceItemRepository`, `ParaclinicalOrderRepository`, `ParaclinicalAttachmentRepository`
  - `service/`: `ParaclinicalCatalogService`, `ParaclinicalOrderService`, `ParaclinicalAttachmentService`
  - `controller/`: `ParaclinicalController`
  - `dto/`: `ParaclinicalServiceForm`, `ParaclinicalResultForm`, `ParaclinicalQueueStats`
- `src/main/resources/templates/paraclinical/`: `queue.html`, `results.html`, `order-detail.html`, `services.html`
- `src/main/resources/db/sqlserver_uc_cls_schema_and_seed.sql`: Script tạo bảng & dữ liệu mẫu cho SQL Server (`SaiGonHealthCareDB`)
- `src/main/resources/i18n/`: `messages.properties`, `messages_vi.properties`, `messages_en.properties`
- Tài liệu kèm theo: `TEST_PLAN_UC_CLS.md`, `DECISION_LOG.md`, `PROGRESS.md`, `docs/uml/UC_CLS_UML.puml`, `docs/uml/UC_CLS_UML_DIAGRAMS.md`, `docs/BAO_CAO_UC_CLS_CH2_CH3_CH4.md`.
