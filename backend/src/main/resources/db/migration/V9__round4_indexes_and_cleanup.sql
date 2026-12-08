-- Round 4 indexes for Wishlist sorting, Admin Orders listing, and expired PasswordResetTokens purge

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Wishlists_UserCreated' AND object_id = OBJECT_ID('dbo.Wishlists'))
BEGIN
    CREATE INDEX IX_Wishlists_UserCreated ON dbo.Wishlists (userId, createdAt DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Orders_OrderDateId' AND object_id = OBJECT_ID('dbo.Orders'))
BEGIN
    CREATE INDEX IX_Orders_OrderDateId ON dbo.Orders (orderDate DESC, orderId DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_PasswordResetTokens_ExpiresAt' AND object_id = OBJECT_ID('dbo.PasswordResetTokens'))
BEGIN
    CREATE INDEX IX_PasswordResetTokens_ExpiresAt ON dbo.PasswordResetTokens (expiresAt, usedAt);
END;
GO
