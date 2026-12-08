-- Round 4 schema consistency: extend View_OrderDetails with variant colorName/sku & add payment CHECK constraints

IF OBJECT_ID('dbo.Orders', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.CK_Orders_PaymentMethod', 'C') IS NULL
        ALTER TABLE dbo.Orders ADD CONSTRAINT CK_Orders_PaymentMethod
            CHECK (paymentMethod IN ('COD', 'VIETQR', 'VNPAY'));

    IF COL_LENGTH('dbo.Orders', 'paymentStatus') IS NOT NULL
       AND OBJECT_ID('dbo.CK_Orders_PaymentStatus', 'C') IS NULL
        ALTER TABLE dbo.Orders ADD CONSTRAINT CK_Orders_PaymentStatus
            CHECK (paymentStatus IN ('UNPAID', 'PENDING', 'PAID', 'FAILED', 'EXPIRED'));
END;
GO

IF OBJECT_ID('dbo.PaymentTransactions', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.CK_PaymentTx_Provider', 'C') IS NULL
        ALTER TABLE dbo.PaymentTransactions ADD CONSTRAINT CK_PaymentTx_Provider
            CHECK (provider IN ('VIETQR', 'VNPAY'));

    IF OBJECT_ID('dbo.CK_PaymentTx_Status', 'C') IS NULL
        ALTER TABLE dbo.PaymentTransactions ADD CONSTRAINT CK_PaymentTx_Status
            CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'EXPIRED'));
END;
GO

CREATE OR ALTER VIEW dbo.View_OrderDetails AS
SELECT
    o.orderId,
    o.userId,
    u.username,
    u.fullName AS accountName,
    o.orderDate,
    o.receiverName,
    o.receiverPhone,
    o.shippingAddress,
    o.note,
    o.paymentMethod,
    o.status,
    o.totalAmount,
    od.detailId,
    od.productId,
    p.productName,
    p.image,
    od.size,
    od.variantId,
    pv.colorName,
    pv.sku,
    od.quantity,
    od.unitPrice,
    (CAST(od.quantity AS BIGINT) * od.unitPrice) AS subTotal
FROM dbo.Orders o
INNER JOIN dbo.Users u ON o.userId = u.userId
INNER JOIN dbo.OrderDetails od ON o.orderId = od.orderId
INNER JOIN dbo.Products p ON od.productId = p.productId
LEFT JOIN dbo.ProductVariants pv ON od.variantId = pv.variantId;
GO
