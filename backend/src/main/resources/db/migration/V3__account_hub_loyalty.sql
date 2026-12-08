-- Milestone M3: Notifications, Loyalty Points & Account Hub Pro

IF COL_LENGTH('dbo.Users', 'loyaltyPoints') IS NULL
BEGIN
    ALTER TABLE dbo.Users
        ADD loyaltyPoints INT NOT NULL CONSTRAINT DF_Users_LoyaltyPoints DEFAULT 0;
END;

IF OBJECT_ID('dbo.Notifications', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.Notifications (
        notificationId INT IDENTITY(1,1) PRIMARY KEY,
        userId         INT NOT NULL
            CONSTRAINT FK_Notifications_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
        title          NVARCHAR(120) NOT NULL,
        message        NVARCHAR(300) NOT NULL,
        type           VARCHAR(20) NOT NULL DEFAULT 'ORDER',
        linkUrl        VARCHAR(200) NULL,
        isRead         BIT NOT NULL DEFAULT 0,
        createdAt      DATETIME NOT NULL DEFAULT GETDATE()
    );
    CREATE INDEX IX_Notifications_UserReadDate ON dbo.Notifications(userId, isRead, createdAt DESC);
END;

IF OBJECT_ID('dbo.LoyaltyTransactions', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.LoyaltyTransactions (
        txId        INT IDENTITY(1,1) PRIMARY KEY,
        userId      INT NOT NULL
            CONSTRAINT FK_LoyaltyTx_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
        orderId     INT NULL,
        pointsDelta INT NOT NULL,
        reason      NVARCHAR(120) NOT NULL,
        createdAt   DATETIME NOT NULL DEFAULT GETDATE()
    );
    CREATE INDEX IX_LoyaltyTx_UserDate ON dbo.LoyaltyTransactions(userId, createdAt DESC);
    CREATE UNIQUE INDEX UX_LoyaltyTx_OrderEarn ON dbo.LoyaltyTransactions(orderId)
        WHERE orderId IS NOT NULL AND pointsDelta > 0;
END;
GO

-- Backfill initial loyalty points from existing completed orders (status = 2)
INSERT INTO dbo.LoyaltyTransactions (userId, orderId, pointsDelta, reason, createdAt)
SELECT
    o.userId,
    o.orderId,
    CASE WHEN o.totalAmount / 1000 < 1 THEN 1 ELSE CAST(o.totalAmount / 1000 AS INT) END,
    CONCAT(N'Tích điểm đơn hàng hoàn thành #', o.orderId),
    o.orderDate
FROM dbo.Orders o
WHERE o.status = 2
  AND NOT EXISTS (
      SELECT 1 FROM dbo.LoyaltyTransactions lt
      WHERE lt.orderId = o.orderId AND lt.pointsDelta > 0
  );

UPDATE u
SET u.loyaltyPoints = ISNULL((
    SELECT SUM(lt.pointsDelta) FROM dbo.LoyaltyTransactions lt WHERE lt.userId = u.userId
), 0)
FROM dbo.Users u;

-- Seed sample notifications for active customers if empty
INSERT INTO dbo.Notifications (userId, title, message, type, linkUrl, isRead, createdAt)
SELECT
    u.userId,
    N'Chào mừng đến SIMMEN Noir–Flame',
    N'Khám phá Kho Voucher mới và tích điểm SIMMEN Points cho mỗi đơn hàng hoàn thành.',
    'PROMO',
    '/vouchers',
    0,
    GETDATE()
FROM dbo.Users u
WHERE u.active = 1
  AND NOT EXISTS (SELECT 1 FROM dbo.Notifications n WHERE n.userId = u.userId);
GO
