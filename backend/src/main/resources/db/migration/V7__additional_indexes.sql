-- Additional composite indexes for Admin Orders, Variants, Product Images, and User role lookups

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Orders_StatusDateId' AND object_id = OBJECT_ID('dbo.Orders'))
BEGIN
    CREATE INDEX IX_Orders_StatusDateId ON dbo.Orders (status, orderDate DESC, orderId DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ProductVariants_ProductActive' AND object_id = OBJECT_ID('dbo.ProductVariants'))
BEGIN
    CREATE INDEX IX_ProductVariants_ProductActive ON dbo.ProductVariants (productId, active);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ProductImages_ProductPrimarySort' AND object_id = OBJECT_ID('dbo.ProductImages'))
BEGIN
    CREATE INDEX IX_ProductImages_ProductPrimarySort ON dbo.ProductImages (productId, isPrimary DESC, sortOrder ASC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Users_RoleActive' AND object_id = OBJECT_ID('dbo.Users'))
BEGIN
    CREATE INDEX IX_Users_RoleActive ON dbo.Users (role, active);
END;
GO
