# Quản lý Phòng khám Đa khoa SaiGon HealthCare (`TKHTTT-QUANLYBENVIEN`)

Đồ án môn **Phân tích Thiết kế Hệ thống Thông tin** — **Nhóm 12** | **GVHD:** Nguyễn Thị Thanh Thủy.

Repository này chứa tài liệu phân công và phân hệ **Cận lâm sàng (`UC-CLS`) & Kế hoạch kiểm thử** do thành viên **Thiện** triển khai theo kiến trúc 3 tầng (Spring Boot MVC) để sẵn sàng ghép vào hệ thống chung của nhóm.

---

## Công nghệ sử dụng
- **Ngôn ngữ & Framework:** Java 21 LTS, Spring Boot 4.2.0 (Spring WebMVC, Thymeleaf, Spring Data JPA/Hibernate, Spring Security, Validation)
- **Giao diện:** Bootstrap 5 (phong cách Tabler / PreClinic, bảng màu `#0F2942` / `#0D9488` / `#F1F5F9`), song ngữ Việt – Anh (`VI / EN`)
- **CSDL:** H2 (chạy thử & test tự động mặc định) và SQL Server (`SaiGonHealthCareDB`, profile `sqlserver`)
- **Build tool:** Maven Wrapper (`mvnw.cmd` — không cần cài Maven trước, chỉ cần JDK 21)

---

## Cấu trúc thư mục chính
- `PhanCongCongViec_Nhom12_SaiGonHealthCare_CoGiaoDien.docx` — Bảng phân công và bộ giao diện tham chiếu của Nhóm 12.
- `saigon-healthcare/` — Source code Spring Boot MVC:
  - `src/main/java/com/saigonhealthcare/paraclinical/` — Phân hệ `UC-CLS` (Entity, Repository, Service, Controller, DTO)
  - `src/main/java/com/saigonhealthcare/common/` & `config/` — Biên liên phân hệ tối thiểu (`Patient`, `Doctor`, `Visit`, `VisitService`), Security 7 vai trò, i18n `VI/EN`
  - `src/main/resources/templates/` — Giao diện Hàng chờ (`queue.html`), Nhập kết quả (`results.html`, `order-detail.html`), Danh mục dịch vụ (`services.html`), Đăng nhập & trang lỗi
  - `src/main/resources/db/sqlserver_uc_cls_schema_and_seed.sql` — Script SQL Server tạo bảng và dữ liệu mẫu
  - `src/test/java/com/saigonhealthcare/` — 18 test tự động TDD (Unit, Integration, Security, WebMVC)
  - `docs/uml/` — Sơ đồ UML chỉnh sửa được (`UC_CLS_UML.puml`, `UC_CLS_UML_DIAGRAMS.md`)
  - `docs/BAO_CAO_UC_CLS_CH2_CH3_CH4.md` — Nội dung báo cáo Word Chương 2, 3, 4 cho `UC-CLS`
  - `TEST_PLAN_UC_CLS.md`, `DECISION_LOG.md`, `PROGRESS.md` — Kế hoạch kiểm thử, nhật ký quyết định và tiến độ

---

## Hướng dẫn chạy nhanh trên Windows

### 1. Chạy kiểm thử tự động (18 test TDD)
```powershell
cd saigon-healthcare
.\mvnw.cmd clean test
```

### 2. Chạy ứng dụng web trên localhost
```powershell
cd saigon-healthcare
.\mvnw.cmd spring-boot:run
```
Mở trình duyệt tại **`http://localhost:8080/login`** và đăng nhập với tài khoản mẫu (mật khẩu chung `123456`):
- **Kỹ thuật viên CLS (Thiện):** `tech_thien` / `123456`
- **Quản trị viên (Linh):** `admin_linh` / `123456`
- **Bác sĩ (Thuận):** `doctor_thuan` / `123456`
- **Bệnh nhân (Tú):** `patient_a` / `123456`

### 3. Chạy với SQL Server (`SaiGonHealthCareDB`)
Chạy script `saigon-healthcare/src/main/resources/db/sqlserver_uc_cls_schema_and_seed.sql` trên SSMS, cập nhật mật khẩu trong `application-sqlserver.properties` (hoặc biến môi trường `DB_PASSWORD`) rồi chạy:
```powershell
cd saigon-healthcare
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=sqlserver
```
