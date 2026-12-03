# Kế hoạch Kiểm thử — Phân hệ Cận lâm sàng (`UC-CLS`) & Tích hợp

**Người điều phối:** Thiện  
**Phương pháp:** Test-Driven Development (Red → Green → Refactor) cho phân hệ `UC-CLS`, kết hợp kịch bản kiểm thử liên phân hệ chuẩn bị cho Mốc M4.

## 1. Chiến lược kiểm thử
1. **Unit / Service Tests (JUnit 5 + Spring Data JPA / H2):** Kiểm tra toàn bộ quy tắc nghiệp vụ 3 tầng ở `Service`.
2. **WebMVC & Security Tests (MockMvc + Spring Security Test):** Kiểm tra HTTP status, phân quyền 7 vai trò, song ngữ `VI/EN`, render đúng view Thymeleaf, bảo mật upload/download tệp.
3. **Kịch bản kiểm thử liên phân hệ (Mốc M4 — chạy tay/end-to-end khi ghép đủ 5 thành viên):**
   `Đặt lịch (Tú) → Tiếp nhận & Thu phí khám (Tú/Linh) → Khám & Chỉ định CLS (Thuận) → Thu phí CLS (Linh) → Thực hiện & Nhập kết quả CLS (Thiện) → Kết luận & Kê đơn (Thuận) → Thu tiền thuốc & Cấp phát (Linh/Hải)`.

---

## 2. Danh sách Test Case tự động (TDD cho `UC-CLS`)

| Mã TC | Nhóm | Mô tả kịch bản | Kết quả mong đợi |
|---|---|---|---|
| **TC-CLS-01** | Danh mục dịch vụ | Tạo dịch vụ CLS hợp lệ (`CLS-XQUANG`, đơn giá 150.000) | Lưu thành công, mặc định `active = true`. |
| **TC-CLS-02** | Danh mục dịch vụ | Tạo trùng mã dịch vụ hoặc đơn giá âm | Từ chối bằng exception nghiệp vụ / validation lỗi. |
| **TC-CLS-03** | Danh mục dịch vụ | Cập nhật giá dịch vụ và bật/tắt trạng thái hoạt động | Lưu đúng giá mới và trạng thái mới. |
| **TC-CLS-04** | Hàng chờ & Lọc | Lọc hàng chờ theo dịch vụ, trạng thái chỉ định, trạng thái thanh toán và từ khóa | Trả về đúng danh sách khớp bộ lọc và 4 số liệu thống kê chính xác. |
| **TC-CLS-05** | Quy tắc thanh toán | Kỹ thuật viên bấm **Tiếp nhận** chỉ định có trạng thái `UNPAID` (`Chưa thu`) | Backend chặn (ném `BusinessException`), trạng thái vẫn là `WAITING_PAYMENT`, không cho chuyển `IN_PROGRESS`. |
| **TC-CLS-06** | Tiếp nhận hợp lệ | Kỹ thuật viên bấm **Tiếp nhận** chỉ định `PAID` + `PENDING` | Chuyển sang `IN_PROGRESS`, ghi nhận thời gian tiếp nhận & kỹ thuật viên thực hiện. |
| **TC-CLS-07** | Tiếp nhận trùng | Tiếp nhận lại chỉ định đã `IN_PROGRESS` hoặc `COMPLETED` | Backend chặn, không ghi đè trạng thái. |
| **TC-CLS-08** | Nhập kết quả | **Lưu tạm** kết quả đang thực hiện | Lưu nội dung/nhận xét, giữ trạng thái `IN_PROGRESS`. |
| **TC-CLS-09** | Hoàn tất & Trạng thái lượt khám | Lượt khám có 2 chỉ định (`Công thức máu`, `Siêu âm`): hoàn tất cái thứ 1 khi cái thứ 2 chưa xong | Chỉ định 1 -> `COMPLETED`; lượt khám **chưa** sang `WAITING_CONCLUSION`. |
| **TC-CLS-10** | Hoàn tất đủ kết quả | Hoàn tất chỉ định cuối cùng của lượt khám | Chỉ định 2 -> `COMPLETED`; lượt khám tự động chuyển sang `WAITING_CONCLUSION` (`Chờ kết luận`). |
| **TC-CLS-11** | Validation kết quả | Bấm **Hoàn tất dịch vụ** khi để trống nội dung kết quả | Backend từ chối, giữ nguyên `IN_PROGRESS`. |
| **TC-CLS-12** | Chỉ định bổ sung | Bác sĩ thêm chỉ định CLS mới khi lượt khám đang `WAITING_CONCLUSION` | Lượt khám quay lại `WAITING_PARACLINICAL` cho đến khi chỉ định mới hoàn tất. |
| **TC-CLS-13** | Sai sót kết quả | Sửa kết quả do sai sót khi lượt khám chưa `COMPLETED`; chặn sửa khi lượt khám đã `COMPLETED` (`Đã khám`) | Cập nhật được và lưu lý do sửa khi chưa kết luận; từ chối nếu đã khám xong. |
| **TC-CLS-14** | Upload & Bảo mật tệp | Upload `.pdf`/`.png` hợp lệ; từ chối `.exe` hoặc tên file `../`; kiểm tra quyền tải tệp | Chỉ `TECHNICIAN`, `DOCTOR`, `ADMIN`, hoặc chính `PATIENT` sở hữu hồ sơ tải được (200); bệnh nhân khác / `PHARMACIST` / `RECEPTIONIST` nhận 403. |
| **TC-CLS-15** | Phân quyền & UI VI/EN | Truy cập `/paraclinical` với `TECHNICIAN` vs `PATIENT`; chuyển `?lang=vi` và `?lang=en` | `TECHNICIAN` 200 OK (hiện đúng bảng & nút theo trạng thái); `PATIENT` nhận 403; nhãn giao diện đổi đúng VI/EN. |

---

## 3. Bộ khung Test Case liên phân hệ (Chuẩn bị cho Mốc M4)
*(Thiện dùng bảng này để tổng hợp kết quả chạy thật khi cả 5 bạn ghép code)*

| Mã kịch bản | Luồng kiểm thử | Các phân hệ tham gia | Kết quả thực tế (M4) |
|---|---|---|---|
| **E2E-01** | Luồng khám có CLS đủ thanh toán → nhập nhiều kết quả → bác sĩ kết luận → cấp phát | Tú, Linh, Thuận, Thiện, Hải | Chờ tích hợp M4 |
| **E2E-02** | Bác sĩ chỉ định CLS nhưng bệnh nhân **chưa đóng tiền** → KTV kiểm tra trên hàng chờ | Thuận, Linh, Thiện | Chờ tích hợp M4 |
| **E2E-03** | Bệnh nhân đóng tiền xong → KTV tiếp nhận → BS chỉ định bổ sung thêm 1 dịch vụ | Linh, Thiện, Thuận | Chờ tích hợp M4 |
| **E2E-04** | Bệnh nhân A cố mở link tải tệp kết quả CLS của Bệnh nhân B | Tú, Linh, Thiện | Chờ tích hợp M4 |

---

## 4. Mẫu tổng hợp Test Case toàn nhóm (Đầu mối: Thiện — Mốc M4)
| Thành viên | Phân hệ phụ trách | Số TC đã viết | Số TC Pass | Số TC Fail / Lỗi tồn đọng | Ghi chú / Hướng xử lý |
|---|---|---:|---:|---:|---|
| **Linh (NT)** | Nền tảng, phân quyền, `UC-TT` | *(Điền ở M4)* | | | |
| **Tú** | Cổng BN, `UC-ĐKK`, `UC-TN` | *(Điền ở M4)* | | | |
| **Thuận** | Bác sĩ, lịch, `UC-KB` | *(Điền ở M4)* | | | |
| **Thiện** | `UC-CLS` (Danh mục, hàng chờ, kết quả, tệp) | 15 (18 test tự động) | 18/18 | 0 | Đã chạy TDD pass trên H2 + kiểm thử HTTP trên localhost:8080 |
| **Hải** | Kho thuốc, `UC-CPT`, Dashboard | *(Điền ở M4)* | | | |
