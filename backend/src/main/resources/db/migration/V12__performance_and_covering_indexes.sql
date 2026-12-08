-- F1-5: Performance and covering indexes for Orders, OrderDetails (StatsService), and unread Notifications

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Orders_UserStatusDate' AND object_id = OBJECT_ID('dbo.Orders'))
BEGIN
    CREATE INDEX IX_Orders_UserStatusDate
        ON dbo.Orders (userId, status, orderDate DESC, orderId DESC);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Orders_StatusDateAmount' AND object_id = OBJECT_ID('dbo.Orders'))
BEGIN
    CREATE INDEX IX_Orders_StatusDateAmount
        ON dbo.Orders (status, orderDate) INCLUDE (totalAmount);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_OrderDetails_ProductCovering' AND object_id = OBJECT_ID('dbo.OrderDetails'))
BEGIN
    CREATE INDEX IX_OrderDetails_ProductCovering
        ON dbo.OrderDetails (productId, orderId) INCLUDE (quantity, unitPrice);
END;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Notifications_UserUnreadCovering' AND object_id = OBJECT_ID('dbo.Notifications'))
BEGIN
    CREATE INDEX IX_Notifications_UserUnreadCovering
        ON dbo.Notifications (userId, createdAt DESC, notificationId DESC)
        WHERE isRead = 0;
END;
GO
