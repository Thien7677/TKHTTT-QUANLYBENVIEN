# Kế hoạch triển khai & Tiến độ — Phân hệ Cận lâm sàng (UC-CLS)

**Phụ trách:** Thiện (Thành viên Nhóm 12)  
**Đề tài:** Quản lý Phòng khám Đa khoa SaiGon HealthCare  
**Công nghệ:** Java 21 LTS, Spring Boot MVC (4.2.0), Thymeleaf, Bootstrap 5 / Tabler, Spring Data JPA, Spring Security, H2 (dev/test) + SQL Server (`SaiGonHealthCareDB`).

## Phạm vi (Scope)
- **Trong phạm vi (In):**
  - Khung nền tảng tối thiểu (`config/`, `common/`, layout fragment, i18n `VI/EN`, security 7 vai trò) để module `UC-CLS` biên dịch, chạy và kiểm thử độc lập trước khi ghép với nhóm trưởng Linh.
  - Danh mục & giá dịch vụ cận lâm sàng (thêm, sửa, tìm kiếm, bật/tắt trạng thái).
  - Hàng chờ chỉ định CLS (thống kê 4 thẻ, tìm kiếm, lọc theo dịch vụ/trạng thái/thanh toán, tiếp nhận có kiểm tra thanh toán ở Backend).
  - Nhập kết quả CLS (lưu tạm, đính kèm tệp PDF/ảnh có kiểm tra định dạng & quyền tải tệp, hoàn tất dịch vụ, tự động chuyển lượt khám sang `Chờ kết luận` khi đủ kết quả, xử lý sai sót/chỉ định bổ sung).
  - Giao diện Thymeleaf chuẩn Tabler/PreClinic (`#0F2942`, `#0D9488`, `#F1F5F9`), song ngữ `VI/EN`, responsive.
  - Kế hoạch kiểm thử (Test Plan) & bộ test tự động TDD (Unit, Integration, Security, WebMVC).
- **Ngoài phạm vi (Out):**
  - Không làm module của Linh, Tú, Thuận, Hải (chỉ tạo interface/entity tối thiểu cho `Patient`, `Visit`, `Doctor` để `UC-CLS` hoạt động và tích hợp).
  - Không mở rộng sang BHYT, nội trú, cổng thanh toán trực tuyến hay thiết bị y tế (đúng Mục 7 tài liệu phân công).

## Checklist tiến độ
- [x] Khởi tạo khung đồ án Spring Boot + Maven Wrapper (`saigon-healthcare/`)
- [x] Hoàn thiện kế hoạch kiểm thử (`TEST_PLAN_UC_CLS.md`) & nhật ký quyết định (`DECISION_LOG.md`)
- [x] Xây dựng mô hình dữ liệu dùng chung tối thiểu & phân hệ `paraclinical` theo TDD (Red → Green → Refactor)
- [x] TDD Danh mục & giá dịch vụ CLS (`ParaclinicalCatalogServiceTest`)
- [x] TDD Hàng chờ chỉ định CLS & chặn tiếp nhận khi chưa thanh toán (`ParaclinicalQueueAndReceiveTest`)
- [x] TDD Nhập kết quả, tệp đính kèm, sai sót/bổ sung & chuyển trạng thái lượt khám (`ParaclinicalResultAndAttachmentTest`)
- [x] TDD Phân quyền Backend, bảo mật tải tệp & giao diện Thymeleaf `VI/EN` (`ParaclinicalWebSecurityAndUiTest`)
- [x] Chạy toàn bộ test (`mvnw clean test package`) và kiểm tra khởi động ứng dụng thực tế trên localhost
