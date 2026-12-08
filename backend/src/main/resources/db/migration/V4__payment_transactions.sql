-- Milestone M4: Online Payments (VietQR & VNPay Sandbox + Idempotent Webhook + Auto-Cancel)

IF COL_LENGTH('dbo.Orders', 'paymentStatus') IS NULL
BEGIN
    ALTER TABLE dbo.Orders
        ADD paymentStatus VARCHAR(20) NOT NULL CONSTRAINT DF_Orders_PaymentStatus DEFAULT 'UNPAID';
END;

IF OBJECT_ID('dbo.PaymentTransactions', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.PaymentTransactions (
        paymentTxId    INT IDENTITY(1,1) PRIMARY KEY,
        orderId        INT NOT NULL UNIQUE
            CONSTRAINT FK_PaymentTx_Orders FOREIGN KEY REFERENCES dbo.Orders(orderId) ON DELETE CASCADE,
        provider       VARCHAR(20) NOT NULL,
        txnRef         VARCHAR(64) NOT NULL UNIQUE,
        idempotencyKey VARCHAR(64) NOT NULL UNIQUE,
        amount         BIGINT NOT NULL CHECK (amount >= 0),
        status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
        gatewayTransNo VARCHAR(64) NULL,
        rawPayload     NVARCHAR(MAX) NULL,
        expiresAt      DATETIME NOT NULL,
        paidAt         DATETIME NULL,
        createdAt      DATETIME NOT NULL DEFAULT GETDATE()
    );
    CREATE INDEX IX_PaymentTx_StatusExpires ON dbo.PaymentTransactions(status, expiresAt);
END;
GO
