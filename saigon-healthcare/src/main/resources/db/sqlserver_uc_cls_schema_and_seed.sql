-- ============================================================================
-- SaiGonHealthCareDB - SQL Server Schema & Seed Script (Phan he UC-CLS)
-- Phu trach: Thien | Phoi hop: Linh (chot schema SaiGonHealthCareDB)
-- ============================================================================

IF DB_ID(N'SaiGonHealthCareDB') IS NULL
BEGIN
    CREATE DATABASE SaiGonHealthCareDB;
END
GO

USE SaiGonHealthCareDB;
GO

-- 1. Cac bang dung chung toi thieu (do Tu / Thuan / Linh quan ly chinh)
IF OBJECT_ID(N'dbo.patients', N'U') IS NULL
CREATE TABLE dbo.patients (
    id         BIGINT IDENTITY(1,1) PRIMARY KEY,
    code       NVARCHAR(30)  NOT NULL UNIQUE,
    full_name  NVARCHAR(120) NOT NULL,
    username   NVARCHAR(60)  NOT NULL UNIQUE
);
GO

IF OBJECT_ID(N'dbo.doctors', N'U') IS NULL
CREATE TABLE dbo.doctors (
    id        BIGINT IDENTITY(1,1) PRIMARY KEY,
    code      NVARCHAR(30)  NOT NULL UNIQUE,
    full_name NVARCHAR(120) NOT NULL,
    specialty NVARCHAR(100) NOT NULL
);
GO

IF OBJECT_ID(N'dbo.visits', N'U') IS NULL
CREATE TABLE dbo.visits (
    id         BIGINT IDENTITY(1,1) PRIMARY KEY,
    visit_code NVARCHAR(30) NOT NULL UNIQUE,
    patient_id BIGINT       NOT NULL FOREIGN KEY REFERENCES dbo.patients(id),
    doctor_id  BIGINT       NOT NULL FOREIGN KEY REFERENCES dbo.doctors(id),
    status     NVARCHAR(30) NOT NULL CHECK (status IN ('IN_PROGRESS', 'WAITING_PARACLINICAL', 'WAITING_CONCLUSION', 'COMPLETED')),
    created_at DATETIME2    NOT NULL DEFAULT SYSDATETIME()
);
GO

-- 2. Cac bang thuoc phan he Can lam sang (UC-CLS - Thien phu trach)
IF OBJECT_ID(N'dbo.paraclinical_services', N'U') IS NULL
CREATE TABLE dbo.paraclinical_services (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    code        NVARCHAR(30)   NOT NULL UNIQUE,
    name        NVARCHAR(150)  NOT NULL,
    category    NVARCHAR(100)  NOT NULL,
    price       DECIMAL(14, 2) NOT NULL CHECK (price >= 0),
    active      BIT            NOT NULL DEFAULT 1,
    description NVARCHAR(500)  NULL
);
GO

IF OBJECT_ID(N'dbo.paraclinical_orders', N'U') IS NULL
CREATE TABLE dbo.paraclinical_orders (
    id                   BIGINT IDENTITY(1,1) PRIMARY KEY,
    order_code           NVARCHAR(30)   NOT NULL UNIQUE,
    visit_id             BIGINT         NOT NULL FOREIGN KEY REFERENCES dbo.visits(id),
    service_id           BIGINT         NOT NULL FOREIGN KEY REFERENCES dbo.paraclinical_services(id),
    payment_status       NVARCHAR(20)   NOT NULL CHECK (payment_status IN ('UNPAID', 'PAID')),
    status               NVARCHAR(30)   NOT NULL CHECK (status IN ('WAITING_PAYMENT', 'PENDING', 'IN_PROGRESS', 'COMPLETED')),
    result_text          NVARCHAR(4000) NULL,
    technician_note      NVARCHAR(2000) NULL,
    correction_reason    NVARCHAR(500)  NULL,
    received_by_username NVARCHAR(60)   NULL,
    received_at          DATETIME2      NULL,
    completed_at         DATETIME2      NULL,
    created_at           DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    updated_at           DATETIME2      NULL
);
GO

IF OBJECT_ID(N'dbo.paraclinical_attachments', N'U') IS NULL
CREATE TABLE dbo.paraclinical_attachments (
    id                   BIGINT IDENTITY(1,1) PRIMARY KEY,
    order_id             BIGINT        NOT NULL FOREIGN KEY REFERENCES dbo.paraclinical_orders(id),
    original_file_name   NVARCHAR(255) NOT NULL,
    stored_file_name     NVARCHAR(120) NOT NULL UNIQUE,
    content_type         NVARCHAR(100) NOT NULL,
    file_size            BIGINT        NOT NULL CHECK (file_size > 0),
    uploaded_by_username NVARCHAR(60)  NOT NULL,
    uploaded_at          DATETIME2     NOT NULL DEFAULT SYSDATETIME()
);
GO

-- 3. Du lieu mau khop Hinh 8.8 va Hinh 8.9
IF NOT EXISTS (SELECT 1 FROM dbo.paraclinical_services)
BEGIN
    INSERT INTO dbo.paraclinical_services (code, name, category, price, active, description) VALUES
    (N'DV-CTM', N'Công thức máu', N'Xét nghiệm', 90000, 1, N'Tổng phân tích tế bào máu'),
    (N'DV-SA',  N'Siêu âm ổ bụng', N'Siêu âm', 180000, 1, N'Siêu âm tổng quát ổ bụng'),
    (N'DV-XQ',  N'X-quang', N'Chẩn đoán hình ảnh', 150000, 1, N'Chụp X-quang kỹ thuật số'),
    (N'DV-XN',  N'Xét nghiệm', N'Xét nghiệm', 120000, 1, N'Xét nghiệm sinh hóa cơ bản');
END
GO
