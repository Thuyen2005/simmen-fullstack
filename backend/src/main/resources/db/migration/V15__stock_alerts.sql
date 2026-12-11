-- F7-4: Out-of-stock / restock notification subscriptions

IF OBJECT_ID('dbo.StockAlerts', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.StockAlerts (
        alertId BIGINT IDENTITY(1,1) PRIMARY KEY,
        productId INT NOT NULL CONSTRAINT FK_StockAlerts_Products FOREIGN KEY REFERENCES dbo.Products(productId) ON DELETE CASCADE,
        variantId INT NULL,
        size NVARCHAR(20) NULL,
        colorName NVARCHAR(50) NULL,
        email NVARCHAR(150) NOT NULL,
        userId INT NULL CONSTRAINT FK_StockAlerts_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE SET NULL,
        status NVARCHAR(20) NOT NULL CONSTRAINT DF_StockAlerts_Status DEFAULT N'PENDING',
        createdAt DATETIME2 NOT NULL CONSTRAINT DF_StockAlerts_CreatedAt DEFAULT SYSDATETIME(),
        notifiedAt DATETIME2 NULL
    );
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_StockAlerts_Product_Email_Status'
      AND object_id = OBJECT_ID('dbo.StockAlerts')
)
BEGIN
    CREATE INDEX IX_StockAlerts_Product_Email_Status
        ON dbo.StockAlerts (productId, email, status);
END;
GO
