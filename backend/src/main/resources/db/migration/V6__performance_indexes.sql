-- Performance indexes for storefront catalog, reviews, order details, and vouchers

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Products_ActiveCreated' AND object_id = OBJECT_ID('dbo.Products'))
BEGIN
    CREATE INDEX IX_Products_ActiveCreated ON dbo.Products (active, createdAt DESC, productId DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Products_Stock' AND object_id = OBJECT_ID('dbo.Products'))
BEGIN
    CREATE INDEX IX_Products_Stock ON dbo.Products (stock);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ProductReviews_ProductCreated' AND object_id = OBJECT_ID('dbo.ProductReviews'))
BEGIN
    CREATE INDEX IX_ProductReviews_ProductCreated ON dbo.ProductReviews (productId, createdAt DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_OrderDetails_OrderId' AND object_id = OBJECT_ID('dbo.OrderDetails'))
BEGIN
    CREATE INDEX IX_OrderDetails_OrderId ON dbo.OrderDetails (orderId);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_OrderDetails_ProductId' AND object_id = OBJECT_ID('dbo.OrderDetails'))
BEGIN
    CREATE INDEX IX_OrderDetails_ProductId ON dbo.OrderDetails (productId);
END;

IF COL_LENGTH('dbo.OrderDetails', 'variantId') IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_OrderDetails_VariantId' AND object_id = OBJECT_ID('dbo.OrderDetails'))
BEGIN
    CREATE INDEX IX_OrderDetails_VariantId ON dbo.OrderDetails (variantId);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Vouchers_ActiveExpires' AND object_id = OBJECT_ID('dbo.Vouchers'))
BEGIN
    CREATE INDEX IX_Vouchers_ActiveExpires ON dbo.Vouchers (active, expiresAt);
END;
GO
