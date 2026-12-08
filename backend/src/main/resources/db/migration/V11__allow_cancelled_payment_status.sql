-- Round 6 schema consistency: allow CANCELLED on Orders.paymentStatus and PaymentTransactions.status

IF OBJECT_ID('dbo.Orders', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.CK_Orders_PaymentStatus', 'C') IS NOT NULL
        ALTER TABLE dbo.Orders DROP CONSTRAINT CK_Orders_PaymentStatus;

    IF COL_LENGTH('dbo.Orders', 'paymentStatus') IS NOT NULL
        ALTER TABLE dbo.Orders ADD CONSTRAINT CK_Orders_PaymentStatus
            CHECK (paymentStatus IN ('UNPAID', 'PENDING', 'PAID', 'FAILED', 'EXPIRED', 'CANCELLED'));
END;
GO

IF OBJECT_ID('dbo.PaymentTransactions', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.CK_PaymentTx_Status', 'C') IS NOT NULL
        ALTER TABLE dbo.PaymentTransactions DROP CONSTRAINT CK_PaymentTx_Status;

    ALTER TABLE dbo.PaymentTransactions ADD CONSTRAINT CK_PaymentTx_Status
        CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'EXPIRED', 'CANCELLED'));
END;
GO
