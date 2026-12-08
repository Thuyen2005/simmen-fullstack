IF OBJECT_ID('dbo.PasswordResetTokens', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.PasswordResetTokens (
        tokenId INT IDENTITY(1,1) PRIMARY KEY,
        userId INT NOT NULL CONSTRAINT FK_PasswordResetTokens_Users FOREIGN KEY REFERENCES dbo.Users(userId) ON DELETE CASCADE,
        tokenHash CHAR(64) NOT NULL CONSTRAINT UQ_PasswordResetTokens_Hash UNIQUE,
        expiresAt DATETIME2 NOT NULL,
        usedAt DATETIME2 NULL,
        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX IX_PasswordResetTokens_User_Expires
        ON dbo.PasswordResetTokens (userId, expiresAt);
END
