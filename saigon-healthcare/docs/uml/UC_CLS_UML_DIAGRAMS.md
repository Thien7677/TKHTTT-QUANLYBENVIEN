# Bộ sơ đồ UML phân hệ Cận lâm sàng (`UC-CLS`)

**Phụ trách:** Thiện  
**Ghi chú chỉnh sửa tài liệu gốc (Mục 3.4 & Mục 7):** Sơ đồ Use Case CLS ở mục 1.3.3 (nghiệp vụ 4) bản gốc gắn nhầm tác nhân chính là `Bác sĩ`; bộ sơ đồ này đã chuẩn hóa tác nhân thực hiện nghiệp vụ cận lâm sàng là **`Kỹ thuật viên (TECHNICIAN)`** (còn `Bác sĩ` là người tạo chỉ định và xem kết quả sau khi hoàn tất).  
File nguồn PlantUML chỉnh sửa được nằm tại: `docs/uml/UC_CLS_UML.puml`.

---

## 1. Sơ đồ Use Case hệ thống (`UC-CLS`)
```mermaid
flowchart LR
    Tech(["Kỹ thuật viên CLS"])
    Admin(["Quản trị viên"])
    Doctor(["Bác sĩ khám"])
    Patient(["Bệnh nhân"])
    Cashier(["Thu ngân (UC-TT)"])

    subgraph UC_CLS ["Phân hệ Cận lâm sàng (UC-CLS)"]
        UC1["Quản lý danh mục & giá dịch vụ"]
        UC2["Tra cứu & lọc hàng chờ chỉ định"]
        UC3["Tiếp nhận chỉ định CLS"]
        UC4["Nhập / lưu tạm kết quả & đính kèm tệp"]
        UC5["Hoàn tất dịch vụ & đồng bộ lượt khám"]
        UC6["Điều chỉnh kết quả do sai sót"]
        UC7["Xem / tải tệp kết quả theo quyền"]
    end

    Admin --> UC1
    Tech --> UC1
    Tech --> UC2
    Tech --> UC3
    Tech --> UC4
    Tech --> UC5
    Tech --> UC6
    Tech --> UC7
    Doctor --> UC7
    Patient --> UC7
    UC3 -. "include: Kiểm tra PAID" .-> Cashier
```

---

## 2. Sơ đồ Activity nghiệp vụ thực hiện & nhập kết quả CLS
```mermaid
flowchart TD
    S([Bắt đầu]) --> A["Bác sĩ chỉ định CLS cho lượt khám"]
    A --> B["Kỹ thuật viên mở Hàng chờ chỉ định"]
    B --> C{"Đã thanh toán PAID?"}
    C -- Chưa thu --> D["Giữ trạng thái Chờ thanh toán / Chặn tiếp nhận"] --> E([Kết thúc])
    C -- Đã thu --> F["Bấm Tiếp nhận -> Đang thực hiện"]
    F --> G["Thực hiện dịch vụ, nhập kết quả & đính kèm PDF/ảnh"]
    G --> H{"Lưu tạm hay Hoàn tất?"}
    H -- Lưu tạm --> I["Giữ trạng thái Đang thực hiện"] --> E
    H -- Hoàn tất --> J{"Tất cả chỉ định của lượt khám đã xong?"}
    J -- Chưa đủ --> K["Giữ lượt khám ở Chờ cận lâm sàng"] --> E
    J -- Đã đủ --> L["Chuyển lượt khám -> Chờ kết luận"] --> E
```

---

## 3. Sơ đồ Communication nghiệp vụ (Liên kết các đối tượng)
```mermaid
flowchart LR
    KTV["1: KTV CLS"] -- "1.1 tìm/tiếp nhận chỉ định" --> HangCho["2: Hàng chờ CLS"]
    HangCho -- "1.2 kiểm tra đã thu tiền" --> ThanhToan["3: Trạng thái Thanh toán"]
    KTV -- "2.1 nhập kết quả & tệp" --> HoSoCLS["4: Kết quả & Tệp CLS"]
    HoSoCLS -- "2.2 kiểm tra đủ kết quả" --> LuotKham["5: Lượt khám"]
    LuotKham -- "2.3 chuyển Chờ kết luận" --> BacSi["6: Bác sĩ"]
```

---

## 4. Sơ đồ Sequence hiện thực hóa theo 3 tầng (Spring Boot MVC)
```mermaid
sequenceDiagram
    actor KTV as Kỹ thuật viên
    participant View as Thymeleaf View
    participant Ctrl as ParaclinicalController
    participant Svc as ParaclinicalOrderService
    participant Att as ParaclinicalAttachmentService
    participant VisitSvc as VisitService
    participant Repo as ParaclinicalOrderRepository

    KTV->>View: Bấm Tiếp nhận (CLS-0042)
    View->>Ctrl: POST /paraclinical/orders/{id}/receive
    Ctrl->>Svc: receiveOrder(id, username)
    Svc->>Repo: findDetailedById(id)
    alt paymentStatus == UNPAID
        Svc-->>Ctrl: BusinessException
        Ctrl-->>View: Redirect /paraclinical (lỗi chưa thanh toán)
    else paymentStatus == PAID & PENDING
        Svc->>Repo: save(IN_PROGRESS)
        Ctrl-->>View: Redirect /paraclinical/orders/{id}
    end

    KTV->>View: Nhập kết quả + tải tệp -> Hoàn tất dịch vụ
    View->>Ctrl: POST /paraclinical/orders/{id}/complete
    Ctrl->>Att: storeAttachment(id, file, username)
    Ctrl->>Svc: completeOrder(id, resultForm)
    Svc->>Repo: save(COMPLETED)
    Svc->>Repo: findByVisitIdWithService(visitId)
    alt Tất cả chỉ định của lượt khám đã COMPLETED
        Svc->>VisitSvc: updateStatus(visitId, WAITING_CONCLUSION)
    end
    Ctrl-->>View: Redirect /paraclinical/orders/{id} (thành công)
```

---

## 5. Sơ đồ Lớp phân tích (`UC-CLS`)
```mermaid
classDiagram
    class KyThuatVien {
        +maNV
        +hoTen
    }
    class LuotKham {
        +maLuotKham
        +trangThai
    }
    class DanhMucDichVuCLS {
        +maDichVu
        +tenDichVu
        +nhomDichVu
        +donGia
        +dangHoatDong
    }
    class ChiDinhCLS {
        +maChiDinh
        +trangThaiThanhToan
        +trangThaiThucHien
        +ketQua
        +nhanXet
        +lyDoDieuChinh
    }
    class TepDinhKem {
        +tenTepGoc
        +loaiTep
        +kichThuoc
    }

    DanhMucDichVuCLS "1" -- "0..*" ChiDinhCLS
    LuotKham "1" *-- "0..*" ChiDinhCLS
    ChiDinhCLS "1" *-- "0..*" TepDinhKem
    KyThuatVien "1" -- "0..*" ChiDinhCLS
```

---

## 6. Sơ đồ Lớp thiết kế (`UC-CLS` & Biên liên phân hệ)
```mermaid
classDiagram
    class Visit {
        +Long id
        +String visitCode
        +VisitStatus status
    }
    class ParaclinicalServiceItem {
        +Long id
        +String code
        +String name
        +String category
        +BigDecimal price
        +boolean active
    }
    class ParaclinicalOrder {
        +Long id
        +String orderCode
        +PaymentStatus paymentStatus
        +ParaclinicalOrderStatus status
        +String resultText
        +String technicianNote
        +String correctionReason
    }
    class ParaclinicalAttachment {
        +Long id
        +String originalFileName
        +String storedFileName
        +String contentType
        +long fileSize
    }
    class ParaclinicalCatalogService
    class ParaclinicalOrderService
    class ParaclinicalAttachmentService
    class ParaclinicalController
    class VisitService

    Visit "1" *-- "0..*" ParaclinicalOrder
    ParaclinicalServiceItem "1" -- "0..*" ParaclinicalOrder
    ParaclinicalOrder "1" *-- "0..*" ParaclinicalAttachment
    ParaclinicalController --> ParaclinicalCatalogService
    ParaclinicalController --> ParaclinicalOrderService
    ParaclinicalController --> ParaclinicalAttachmentService
    ParaclinicalOrderService --> VisitService
```
