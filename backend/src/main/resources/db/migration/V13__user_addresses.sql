-- F3-1: Saved customer shipping addresses

IF OBJECT_ID('dbo.UserAddresses', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.UserAddresses (
        addressId INT IDENTITY(1,1) PRIMARY KEY,
        userId INT NOT NULL CONSTRAINT FK_UserAddresses_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
        label NVARCHAR(50) NOT NULL CONSTRAINT DF_UserAddresses_Label DEFAULT N'Nhà riêng',
        receiverName NVARCHAR(100) NOT NULL,
        receiverPhone VARCHAR(15) NOT NULL,
        addressLine NVARCHAR(255) NOT NULL,
        isDefault BIT NOT NULL CONSTRAINT DF_UserAddresses_IsDefault DEFAULT 0,
        createdAt DATETIME2 NOT NULL CONSTRAINT DF_UserAddresses_CreatedAt DEFAULT SYSDATETIME()
    );
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_UserAddresses_UserDefault'
      AND object_id = OBJECT_ID('dbo.UserAddresses')
)
BEGIN
    CREATE INDEX IX_UserAddresses_UserDefault
        ON dbo.UserAddresses (userId, isDefault DESC, addressId DESC);
END;
GO
