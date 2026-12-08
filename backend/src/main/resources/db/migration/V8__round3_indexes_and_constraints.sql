-- Round 3 catalog price-sorting indexes and Voucher DB-level invariant check constraints

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Products_ActiveCategoryPrice' AND object_id = OBJECT_ID('dbo.Products'))
BEGIN
    CREATE INDEX IX_Products_ActiveCategoryPrice ON dbo.Products (active, categoryId, price);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Products_ActivePrice' AND object_id = OBJECT_ID('dbo.Products'))
BEGIN
    CREATE INDEX IX_Products_ActivePrice ON dbo.Products (active, price);
END;

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_Vouchers_UsedWithinLimit' AND parent_object_id = OBJECT_ID('dbo.Vouchers'))
BEGIN
    ALTER TABLE dbo.Vouchers WITH CHECK ADD CONSTRAINT CK_Vouchers_UsedWithinLimit CHECK (usedCount <= usageLimit);
END;

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_Vouchers_PercentMax100' AND parent_object_id = OBJECT_ID('dbo.Vouchers'))
BEGIN
    ALTER TABLE dbo.Vouchers WITH CHECK ADD CONSTRAINT CK_Vouchers_PercentMax100 CHECK (discountType <> 'PERCENT' OR discountValue <= 100);
END;
GO
