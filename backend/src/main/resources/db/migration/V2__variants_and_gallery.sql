-- Milestone M2: ProductVariants (SKU Size/Color stock & price) + ProductImages (Multi-image gallery)

IF OBJECT_ID('dbo.ProductVariants', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ProductVariants (
        variantId     INT IDENTITY(1,1) PRIMARY KEY,
        productId     INT NOT NULL
            CONSTRAINT FK_ProductVariants_Products FOREIGN KEY REFERENCES dbo.Products(productId) ON DELETE CASCADE,
        sku           VARCHAR(50) NOT NULL UNIQUE,
        size          VARCHAR(10) NOT NULL,
        colorName     NVARCHAR(40) NOT NULL DEFAULT N'Mặc định',
        colorHex      VARCHAR(7) NOT NULL DEFAULT '#141216',
        stock         INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
        priceOverride BIGINT NULL CHECK (priceOverride IS NULL OR priceOverride >= 0),
        active        BIT NOT NULL DEFAULT 1,
        CONSTRAINT UQ_ProductVariants_ProdSizeColor UNIQUE (productId, size, colorName)
    );
    CREATE INDEX IX_ProductVariants_ProductId ON dbo.ProductVariants(productId);
END;

IF OBJECT_ID('dbo.ProductImages', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ProductImages (
        imageId   INT IDENTITY(1,1) PRIMARY KEY,
        productId INT NOT NULL
            CONSTRAINT FK_ProductImages_Products FOREIGN KEY REFERENCES dbo.Products(productId) ON DELETE CASCADE,
        imageUrl  NVARCHAR(255) NOT NULL,
        altText   NVARCHAR(150) NULL,
        sortOrder INT NOT NULL DEFAULT 0,
        isPrimary BIT NOT NULL DEFAULT 0
    );
    CREATE INDEX IX_ProductImages_ProductId ON dbo.ProductImages(productId, sortOrder);
END;

IF COL_LENGTH('dbo.OrderDetails', 'variantId') IS NULL
BEGIN
    ALTER TABLE dbo.OrderDetails
        ADD variantId INT NULL
            CONSTRAINT FK_OrderDetails_Variants FOREIGN KEY REFERENCES dbo.ProductVariants(variantId);
END;
GO

-- Backfill ProductVariants from Products.sizeList and Products.stock
;WITH SplitSizes AS (
    SELECT
        p.productId,
        p.productName,
        p.stock,
        UPPER(LTRIM(RTRIM(s.value))) AS sizeCode,
        ROW_NUMBER() OVER (PARTITION BY p.productId ORDER BY (SELECT NULL)) AS rn,
        COUNT(*) OVER (PARTITION BY p.productId) AS totalSizes,
        CASE
            WHEN p.productName LIKE N'%Đen%' THEN N'Đen Obsidian'
            WHEN p.productName LIKE N'%Trắng%' THEN N'Trắng Sứ'
            WHEN p.productName LIKE N'%Navy%' OR p.productName LIKE N'%Xanh Than%' THEN N'Xanh Navy'
            WHEN p.productName LIKE N'%Indigo%' THEN N'Xanh Indigo'
            WHEN p.productName LIKE N'%Xanh Nhạt%' THEN N'Xanh Nhạt'
            WHEN p.productName LIKE N'%Xanh Rêu%' THEN N'Xanh Rêu'
            WHEN p.productName LIKE N'%Be%' OR p.productName LIKE N'%Kem%' THEN N'Be Cát'
            WHEN p.productName LIKE N'%Xám%' THEN N'Xám Khói'
            ELSE N'Mặc định'
        END AS colorName,
        CASE
            WHEN p.productName LIKE N'%Đen%' THEN '#141216'
            WHEN p.productName LIKE N'%Trắng%' THEN '#F4F2EE'
            WHEN p.productName LIKE N'%Navy%' OR p.productName LIKE N'%Xanh Than%' THEN '#1B2A4A'
            WHEN p.productName LIKE N'%Indigo%' THEN '#2B4570'
            WHEN p.productName LIKE N'%Xanh Nhạt%' THEN '#A7C7E7'
            WHEN p.productName LIKE N'%Xanh Rêu%' THEN '#4A5D4E'
            WHEN p.productName LIKE N'%Be%' OR p.productName LIKE N'%Kem%' THEN '#D4C3A3'
            WHEN p.productName LIKE N'%Xám%' THEN '#6C7075'
            ELSE '#141216'
        END AS colorHex
    FROM dbo.Products p
    CROSS APPLY STRING_SPLIT(ISNULL(NULLIF(LTRIM(RTRIM(p.sizeList)), ''), 'M,L,XL,XXL'), ',') s
    WHERE LTRIM(RTRIM(s.value)) <> ''
      AND NOT EXISTS (SELECT 1 FROM dbo.ProductVariants pv WHERE pv.productId = p.productId)
)
INSERT INTO dbo.ProductVariants (productId, sku, size, colorName, colorHex, stock, priceOverride, active)
SELECT
    ss.productId,
    CONCAT('SM-', RIGHT(CONCAT('000', ss.productId), 3), '-', UPPER(ss.sizeCode), '-', ss.rn),
    ss.sizeCode,
    ss.colorName,
    ss.colorHex,
    (ss.stock / ss.totalSizes) + CASE WHEN ss.rn <= (ss.stock % ss.totalSizes) THEN 1 ELSE 0 END,
    NULL,
    1
FROM SplitSizes ss;

-- Backfill primary image in ProductImages for every product without gallery rows
INSERT INTO dbo.ProductImages (productId, imageUrl, altText, sortOrder, isPrimary)
SELECT
    p.productId,
    p.image,
    p.productName,
    0,
    1
FROM dbo.Products p
WHERE NOT EXISTS (SELECT 1 FROM dbo.ProductImages pi WHERE pi.productId = p.productId);

-- Add a companion lookbook image for gallery demonstration on existing seeded items
INSERT INTO dbo.ProductImages (productId, imageUrl, altText, sortOrder, isPrimary)
SELECT
    p.productId,
    CASE ((p.productId) % 4)
        WHEN 0 THEN 'images_simmen/sp21.jpg'
        WHEN 1 THEN 'images_simmen/sp05.jpg'
        WHEN 2 THEN 'images_simmen/sp13.jpg'
        ELSE 'images_simmen/sp24.jpg'
    END,
    CONCAT(p.productName, N' — Góc phối đồ gợi ý'),
    1,
    0
FROM dbo.Products p
WHERE p.image NOT IN ('images_simmen/default.jpg')
  AND (SELECT COUNT(*) FROM dbo.ProductImages pi WHERE pi.productId = p.productId) = 1;

-- Link existing OrderDetails rows to matching ProductVariants
UPDATE od
SET od.variantId = pv.variantId
FROM dbo.OrderDetails od
CROSS APPLY (
    SELECT TOP 1 v.variantId
    FROM dbo.ProductVariants v
    WHERE v.productId = od.productId AND UPPER(v.size) = UPPER(od.size)
    ORDER BY v.variantId ASC
) pv
WHERE od.variantId IS NULL;
GO
