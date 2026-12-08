-- F5-1: Review moderation visibility column and covering index

IF COL_LENGTH('dbo.ProductReviews', 'isHidden') IS NULL
BEGIN
    ALTER TABLE dbo.ProductReviews
        ADD isHidden BIT NOT NULL CONSTRAINT DF_ProductReviews_IsHidden DEFAULT 0;
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_ProductReviews_ProductVisible'
      AND object_id = OBJECT_ID('dbo.ProductReviews')
)
BEGIN
    CREATE INDEX IX_ProductReviews_ProductVisible
        ON dbo.ProductReviews (productId, isHidden, createdAt DESC, reviewId DESC);
END;
GO
