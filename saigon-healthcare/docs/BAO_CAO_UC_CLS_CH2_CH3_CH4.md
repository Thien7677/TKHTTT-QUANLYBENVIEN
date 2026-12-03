# Nội dung Báo cáo Đồ án — Phân hệ Cận lâm sàng (`UC-CLS`) & Kiểm thử

**Người thực hiện:** Thiện (Nhóm 12)  
**Lưu ý rà soát tài liệu gốc (Chương 1 – Mục 1.3.3, nghiệp vụ 4):** Trong tài liệu gốc, sơ đồ Use Case Cận lâm sàng từng gắn nhãn tác nhân là *Bác sĩ*, chưa thống nhất với đặc tả nêu *Kỹ thuật viên* là tác nhân chính. Trên bản sao báo cáo mới, nhóm thống nhất sửa tác nhân chính thực hiện `UC-CLS` thành **Kỹ thuật viên (`TECHNICIAN`)**; Bác sĩ chỉ là người tạo chỉ định (`UC-KB`) và nhận lại kết quả để kết luận.

---

## CHƯƠNG 2. PHÂN TÍCH YÊU CẦU & ĐẶC TẢ USE CASE `UC-CLS`

### 2.1. Yêu cầu chức năng
1. **Quản lý danh mục & giá dịch vụ cận lâm sàng:** Thêm mới, cập nhật tên/nhóm/đơn giá/mô tả, tìm kiếm, bật/tắt trạng thái áp dụng (`Hoạt động` / `Ngừng áp dụng`), không cho trùng mã dịch vụ và không cho đơn giá âm.
2. **Hàng chờ chỉ định cận lâm sàng:** Hiển thị 4 thẻ thống kê (`Tổng chỉ định`, `Chờ thanh toán`, `Đang thực hiện`, `Có kết quả`); tìm kiếm theo mã chỉ định, bệnh nhân, dịch vụ; lọc theo dịch vụ, trạng thái chỉ định và trạng thái thanh toán; phân trang.
3. **Tiếp nhận thực hiện dịch vụ:** Chỉ cho phép Kỹ thuật viên tiếp nhận khi chỉ định đã thanh toán (`PAID`) và đang ở trạng thái `Chờ thực hiện` (`PENDING`). Backend bắt buộc kiểm tra lại điều kiện thanh toán.
4. **Nhập, lưu tạm, đính kèm tệp và hoàn tất kết quả:** Cho phép nhập nội dung kết quả, nhận xét chuyên môn và đính kèm tệp `.pdf`, `.png`, `.jpg`, `.jpeg`; hỗ trợ *Lưu tạm* (giữ `Đang thực hiện`) và *Hoàn tất dịch vụ* (bắt buộc có nội dung kết quả, chuyển sang `Đã có kết quả`).
5. **Đồng bộ trạng thái lượt khám & chỉ định bổ sung:** Một lượt khám có thể có nhiều chỉ định hoặc được bác sĩ chỉ định bổ sung. Hệ thống chỉ chuyển trạng thái lượt khám sang **`Chờ kết luận`** (`WAITING_CONCLUSION`) khi **tất cả** chỉ định CLS của lượt khám đều đã `COMPLETED`.
6. **Xử lý sai sót kết quả:** Cho phép Kỹ thuật viên cập nhật điều chỉnh kết quả kèm lý do khi lượt khám chưa kết thúc (`COMPLETED`); khóa chỉnh sửa sau khi bác sĩ đã hoàn tất kết luận lượt khám.
7. **Bảo mật tải tệp & phân quyền:** Chỉ `TECHNICIAN`, `DOCTOR`, `ADMIN`, hoặc chính `PATIENT` sở hữu hồ sơ lượt khám mới được tải tệp đính kèm kết quả.

### 2.2. Đặc tả Use Case `UC-CLS`: Thực hiện và trả kết quả cận lâm sàng
- **Tác nhân chính:** Kỹ thuật viên (`TECHNICIAN`)
- **Tác nhân liên quan:** Bác sĩ (`DOCTOR`), Thu ngân (`CASHIER` qua trạng thái thanh toán), Bệnh nhân (`PATIENT`), Quản trị viên (`ADMIN`)
- **Tiền điều kiện:**
  - Người dùng đã đăng nhập với vai trò `TECHNICIAN` (hoặc `ADMIN`).
  - Bác sĩ đã tạo chỉ định CLS cho lượt khám đang mở.
- **Hậu điều kiện:**
  - Kết quả CLS và tệp đính kèm (nếu có) được lưu vào CSDL (`paraclinical_orders`, `paraclinical_attachments`).
  - Nếu toàn bộ chỉ định của lượt khám đã hoàn tất, trạng thái lượt khám chuyển thành `WAITING_CONCLUSION`.
- **Luồng sự kiện chính:**
  1. Kỹ thuật viên mở màn hình **Hàng chờ chỉ định cận lâm sàng** (`/paraclinical`).
  2. Hệ thống hiển thị thống kê và danh sách chỉ định theo bộ lọc.
  3. Với chỉ định có trạng thái thanh toán `Đã thu` và trạng thái `Chờ thực hiện`, Kỹ thuật viên bấm **Tiếp nhận**.
  4. Hệ thống kiểm tra thanh toán ở Backend, chuyển chỉ định sang `Đang thực hiện` và mở trang **Nhập kết quả dịch vụ** (`/paraclinical/orders/{id}`).
  5. Kỹ thuật viên nhập nội dung kết quả, nhận xét chuyên môn, chọn tệp đính kèm (nếu có) và bấm **Hoàn tất dịch vụ**.
  6. Hệ thống lưu tệp an toàn (UUID ngoài webroot), cập nhật chỉ định sang `Đã có kết quả` và kiểm tra các chỉ định còn lại của lượt khám; nếu đủ toàn bộ kết quả, chuyển lượt khám sang `Chờ kết luận`.
- **Luồng phụ / Ngoại lệ:**
  - **E1 (Chưa thanh toán):** Chỉ định ở trạng thái `Chưa thu` hiển thị dấu `—` trên giao diện và bị `ParaclinicalOrderService.receiveOrder()` ném `BusinessException` nếu gọi trực tiếp Backend.
  - **E2 (Lưu tạm):** Kỹ thuật viên bấm **Lưu kết quả** để lưu nháp mà chưa hoàn tất; chỉ định giữ nguyên `Đang thực hiện`.
  - **E3 (Sai sót / Chỉ định bổ sung):** Nếu cần sửa kết quả trước khi bác sĩ chốt hồ sơ, Kỹ thuật viên nhập *Lý do điều chỉnh* để cập nhật; nếu bác sĩ thêm chỉ định mới khi lượt khám đang `Chờ kết luận`, lượt khám quay lại `Chờ cận lâm sàng`.
  - **E4 (Tệp không hợp lệ / Trái quyền):** Tệp không thuộc `.pdf/.png/.jpg/.jpeg` hoặc chứa ký tự đường dẫn bị từ chối; người dùng khác vai trò hoặc bệnh nhân khác tải tệp nhận `403 Forbidden`.

---

## CHƯƠNG 3. THIẾT KẾ HỆ THỐNG (PHÂN HỆ `UC-CLS`)

### 3.1. Thiết kế kiến trúc 3 tầng
- **Presentation Layer (`Controller` & `Thymeleaf View`):** `ParaclinicalController`, `queue.html`, `results.html`, `order-detail.html`, `services.html`, song ngữ `VI/EN` (`messages_vi.properties`, `messages_en.properties`), phân quyền qua `SecurityConfig`.
- **Business Logic Layer (`Service` & `DTO`):** `ParaclinicalCatalogService`, `ParaclinicalOrderService`, `ParaclinicalAttachmentService`, giao tiếp với module Khám bệnh thông qua biên `VisitService` (không gọi trực tiếp `Repository` của module khác).
- **Data Access Layer (`Repository` & `Entity`):** `ParaclinicalServiceItem`, `ParaclinicalOrder`, `ParaclinicalAttachment` ánh xạ xuống các bảng `paraclinical_services`, `paraclinical_orders`, `paraclinical_attachments` trong SQL Server (`SaiGonHealthCareDB`).

### 3.2. Thiết kế dữ liệu chính
- **`paraclinical_services`:** `id`, `code` (UNIQUE), `name`, `category`, `price` (`>= 0`), `active`, `description`.
- **`paraclinical_orders`:** `id`, `order_code` (UNIQUE), `visit_id` (FK -> `visits`), `service_id` (FK -> `paraclinical_services`), `payment_status` (`UNPAID`/`PAID`), `status` (`WAITING_PAYMENT`/`PENDING`/`IN_PROGRESS`/`COMPLETED`), `result_text`, `technician_note`, `correction_reason`, `received_by_username`, `received_at`, `completed_at`, `created_at`, `updated_at`.
- **`paraclinical_attachments`:** `id`, `order_id` (FK -> `paraclinical_orders`), `original_file_name`, `stored_file_name` (UNIQUE), `content_type`, `file_size`, `uploaded_by_username`, `uploaded_at`.

### 3.3. Thiết kế giao diện thống nhất
- Tuân thủ bộ màu quy chuẩn của nhóm: Navy `#0F2942` (sidebar, tiêu đề), Teal `#0D9488` (menu đang chọn, nút chính, liên kết thao tác), nền `#F1F5F9`, thẻ trắng `#FFFFFF`.
- Đầy đủ 4 màn hình: Hàng chờ chỉ định CLS (`/paraclinical`), Không gian nhập kết quả CLS (`/paraclinical/results`), Nhập/Xem/Điều chỉnh chi tiết kết quả (`/paraclinical/orders/{id}`), Quản lý danh mục & giá dịch vụ (`/paraclinical/services`).

---

## CHƯƠNG 4. CÀI ĐẶT, KIỂM THỬ VÀ HƯỚNG DẪN DEMO

### 4.1. Kết quả kiểm thử tự động (TDD — `.\mvnw.cmd clean test package`)
| Bộ test | Số test | Kết quả | Nội dung kiểm chứng |
|---|---:|---|---|
| `ParaclinicalCatalogServiceTest` | 4 | Pass (0 lỗi) | Tạo dịch vụ, chặn trùng mã/giá âm, cập nhật giá & trạng thái, tìm kiếm |
| `ParaclinicalQueueAndReceiveTest` | 3 | Pass (0 lỗi) | Chặn tiếp nhận chưa thu tiền, tiếp nhận hợp lệ & chống nhận trùng, thống kê & lọc |
| `ParaclinicalResultAndAttachmentTest` | 5 | Pass (0 lỗi) | Lưu tạm, chuyển `WAITING_CONCLUSION` khi đủ mọi chỉ định, bổ sung/sai sót, upload & phân quyền tệp |
| `ParaclinicalWebSecurityAndUiTest` | 5 | Pass (0 lỗi) | Giao diện `VI/EN`, phân quyền 403/200, nhận/hoàn tất qua HTTP, tải tệp đúng chủ sở hữu |
| `SaiGonHealthCareApplicationTests` | 1 | Pass (0 lỗi) | Khởi tạo toàn bộ Spring Boot Context |
| **Tổng cộng** | **18** | **18/18 Pass** | Chạy sạch trên Java 21 + H2 in-memory (`exit code 0`) |

### 4.2. Hướng dẫn thao tác demo cho Thiện
1. Chạy lệnh `.\mvnw.cmd spring-boot:run` trong thư mục `saigon-healthcare/`.
2. Mở trình duyệt vào `http://localhost:8080/login`, đăng nhập với tài khoản Kỹ thuật viên `tech_thien` / `123456`.
3. Kiểm tra trang **Cận lâm sàng** (`/paraclinical`): thử lọc, bấm **Tiếp nhận** trên `CLS-0042`, kiểm tra `CLS-0044` (Chưa thu) không có nút tiếp nhận.
4. Vào mục **Nhập kết quả CLS** (`/paraclinical/results`) hoặc bấm **Nhập kết quả** trên `CLS-0043`: nhập nội dung kết quả, tải tệp `.pdf`/`.png`, thử bấm **Lưu kết quả** hoặc **Hoàn tất dịch vụ**.
5. Vào mục **Danh mục dịch vụ CLS** (`/paraclinical/services`) để thêm/sửa dịch vụ và đổi ngôn ngữ **`VI | EN`** trên góc phải.
