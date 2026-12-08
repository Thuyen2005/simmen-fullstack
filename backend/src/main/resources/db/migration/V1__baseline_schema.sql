-- Baseline Schema for SIMMEN Menswear (SQL Server)
-- Executed only on fresh/empty databases; existing databases are baselined at version 1.

CREATE TABLE dbo.Categories (
    categoryId   INT IDENTITY(1,1) PRIMARY KEY,
    categoryName NVARCHAR(100) NOT NULL UNIQUE,
    description  NVARCHAR(255) NULL
);

CREATE TABLE dbo.Products (
    productId   INT IDENTITY(1,1) PRIMARY KEY,
    productName NVARCHAR(150) NOT NULL,
    price       BIGINT NOT NULL CHECK (price >= 0),
    stock       INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    sizeList    VARCHAR(50) NOT NULL DEFAULT 'M,L,XL,XXL',
    image       NVARCHAR(255) NOT NULL,
    description NVARCHAR(MAX) NULL,
    categoryId  INT NOT NULL CONSTRAINT FK_Products_Categories FOREIGN KEY REFERENCES dbo.Categories(categoryId),
    active      BIT NOT NULL DEFAULT 1,
    createdAt   DATETIME NOT NULL DEFAULT GETDATE()
);

CREATE TABLE dbo.Users (
    userId    INT IDENTITY(1,1) PRIMARY KEY,
    username  VARCHAR(50) NOT NULL UNIQUE,
    password  VARCHAR(100) NOT NULL,
    fullName  NVARCHAR(100) NOT NULL,
    phone     VARCHAR(15) NULL,
    email     VARCHAR(100) NULL UNIQUE,
    address   NVARCHAR(255) NULL,
    role      INT NOT NULL DEFAULT 0 CHECK (role IN (0, 1)),
    active    BIT NOT NULL DEFAULT 1,
    createdAt DATETIME NOT NULL DEFAULT GETDATE()
);

CREATE TABLE dbo.Orders (
    orderId         INT IDENTITY(1,1) PRIMARY KEY,
    userId          INT NOT NULL CONSTRAINT FK_Orders_Users FOREIGN KEY REFERENCES dbo.Users(userId),
    orderDate       DATETIME NOT NULL DEFAULT GETDATE(),
    receiverName    NVARCHAR(100) NOT NULL,
    receiverPhone   VARCHAR(15) NOT NULL,
    shippingAddress NVARCHAR(255) NOT NULL,
    note            NVARCHAR(255) NULL,
    shippingFee     BIGINT NOT NULL DEFAULT 0 CHECK (shippingFee >= 0),
    discountAmount  BIGINT NOT NULL DEFAULT 0 CHECK (discountAmount >= 0),
    voucherCode     VARCHAR(30) NULL,
    totalAmount     BIGINT NOT NULL CHECK (totalAmount >= 0),
    paymentMethod   VARCHAR(30) NOT NULL DEFAULT 'COD',
    status          INT NOT NULL DEFAULT 0 CHECK (status IN (0, 1, 2, 3))
);

CREATE TABLE dbo.Vouchers (
    voucherId      INT IDENTITY(1,1) PRIMARY KEY,
    code           VARCHAR(30) NOT NULL UNIQUE,
    discountType   VARCHAR(15) NOT NULL CHECK (discountType IN ('FIXED', 'PERCENT')),
    discountValue  BIGINT NOT NULL CHECK (discountValue > 0),
    maxDiscount    BIGINT NULL,
    minOrderAmount BIGINT NOT NULL DEFAULT 0 CHECK (minOrderAmount >= 0),
    usageLimit     INT NOT NULL DEFAULT 100 CHECK (usageLimit > 0),
    usedCount      INT NOT NULL DEFAULT 0 CHECK (usedCount >= 0),
    expiresAt      DATETIME NULL,
    active         BIT NOT NULL DEFAULT 1
);

CREATE TABLE dbo.Wishlists (
    wishlistId INT IDENTITY(1,1) PRIMARY KEY,
    userId     INT NOT NULL CONSTRAINT FK_Wishlists_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
    productId  INT NOT NULL CONSTRAINT FK_Wishlists_Products FOREIGN KEY REFERENCES dbo.Products(productId) ON DELETE CASCADE,
    createdAt  DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT UQ_Wishlists_UserProduct UNIQUE (userId, productId)
);

CREATE TABLE dbo.ProductReviews (
    reviewId  INT IDENTITY(1,1) PRIMARY KEY,
    productId INT NOT NULL CONSTRAINT FK_ProductReviews_Products FOREIGN KEY REFERENCES dbo.Products(productId) ON DELETE CASCADE,
    userId    INT NOT NULL CONSTRAINT FK_ProductReviews_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
    rating    INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment   NVARCHAR(500) NOT NULL,
    createdAt DATETIME NOT NULL DEFAULT GETDATE()
);

CREATE TABLE dbo.OrderDetails (
    detailId  INT IDENTITY(1,1) PRIMARY KEY,
    orderId   INT NOT NULL CONSTRAINT FK_OrderDetails_Orders FOREIGN KEY REFERENCES dbo.Orders(orderId) ON DELETE CASCADE,
    productId INT NOT NULL CONSTRAINT FK_OrderDetails_Products FOREIGN KEY REFERENCES dbo.Products(productId),
    size      VARCHAR(10) NOT NULL,
    quantity  INT NOT NULL CHECK (quantity > 0),
    unitPrice BIGINT NOT NULL CHECK (unitPrice >= 0)
);

CREATE INDEX IX_Products_CategoryId ON dbo.Products(categoryId);
CREATE INDEX IX_Orders_UserId_OrderDate ON dbo.Orders(userId, orderDate DESC);
CREATE INDEX IX_Orders_Status ON dbo.Orders(status);
GO

CREATE VIEW dbo.View_OrderDetails AS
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
    od.quantity,
    od.unitPrice,
    (CAST(od.quantity AS BIGINT) * od.unitPrice) AS subTotal
FROM dbo.Orders o
INNER JOIN dbo.Users u ON o.userId = u.userId
INNER JOIN dbo.OrderDetails od ON o.orderId = od.orderId
INNER JOIN dbo.Products p ON od.productId = p.productId;
GO

CREATE VIEW dbo.View_DailyRevenue AS
SELECT
    CAST(o.orderDate AS DATE) AS revenueDate,
    COUNT(o.orderId) AS completedOrders,
    ISNULL(SUM(o.totalAmount), 0) AS dailyRevenue
FROM dbo.Orders o
WHERE o.status = 2
GROUP BY CAST(o.orderDate AS DATE);
GO
