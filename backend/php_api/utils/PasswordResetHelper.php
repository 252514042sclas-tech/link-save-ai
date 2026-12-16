<?php
/**
 * Gmail OTP Password Recovery Helper
 *
 * Security design:
 * - 6-digit OTP generated with CSPRNG random_int()
 * - Stores ONLY contextual SHA-256 OTP hashes (email + OTP), never plaintext OTPs
 * - 10-minute OTP expiry, max 5 failed attempts (with row lock FOR UPDATE)
 * - 60-second resend cooldown + 15-minute request rate limit
 * - After OTP verification, clears OTP hash and issues a single-use 64-hex reset grant
 *   (stored as SHA-256 hash) valid for 15 minutes
 */

class PasswordResetHelper {
    public const OTP_EXPIRY_MINUTES = 10;
    public const RESEND_COOLDOWN_SECONDS = 60;
    public const GRANT_EXPIRY_MINUTES = 15;
    public const MAX_OTP_ATTEMPTS = 5;
    public const MAX_REQUESTS_PER_WINDOW = 5;

    public static function ensureSchema(PDO $pdo): void {
        static $checked = false;
        if ($checked) {
            return;
        }
        $checked = true;

        // Ensure password_resets exists even on fresh databases initialized before OTP migration
        $pdo->exec("
            CREATE TABLE IF NOT EXISTS `password_resets` (
              `id` int NOT NULL AUTO_INCREMENT,
              `email` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
              `token` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
              `otp_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
              `code_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
              `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
              `expires_at` timestamp NULL DEFAULT NULL,
              `otp_expires_at` datetime DEFAULT NULL,
              `resend_available_at` datetime DEFAULT NULL,
              `verified_at` datetime DEFAULT NULL,
              `reset_grant_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
              `reset_grant_expires_at` datetime DEFAULT NULL,
              `used` tinyint(1) DEFAULT '0',
              `attempts` int NOT NULL DEFAULT '0',
              PRIMARY KEY (`id`),
              KEY `idx_email` (`email`),
              KEY `idx_token` (`token`),
              KEY `idx_pr_email_used` (`email`,`used`),
              KEY `idx_pr_grant_hash` (`reset_grant_hash`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        ");

        // Ensure legacy `token` column permits NULL for OTP-only rows
        $tokenCol = $pdo->query("SHOW COLUMNS FROM password_resets LIKE 'token'")->fetch();
        if ($tokenCol && strtoupper((string)($tokenCol['Null'] ?? '')) === 'NO') {
            $pdo->exec("ALTER TABLE password_resets MODIFY COLUMN token VARCHAR(64) NULL");
        }

        $columns = [
            'otp_hash'               => "VARCHAR(64) NULL AFTER token",
            'code_hash'              => "VARCHAR(64) NULL AFTER otp_hash",
            'otp_expires_at'         => "DATETIME NULL AFTER expires_at",
            'resend_available_at'    => "DATETIME NULL AFTER otp_expires_at",
            'verified_at'            => "DATETIME NULL AFTER resend_available_at",
            'reset_grant_hash'       => "VARCHAR(64) NULL AFTER verified_at",
            'reset_grant_expires_at' => "DATETIME NULL AFTER reset_grant_hash",
            'attempts'               => "INT NOT NULL DEFAULT 0 AFTER used",
        ];

        foreach ($columns as $col => $definition) {
            $exists = $pdo->query("SHOW COLUMNS FROM password_resets LIKE " . $pdo->quote($col))->fetch();
            if (!$exists) {
                $pdo->exec("ALTER TABLE password_resets ADD COLUMN `{$col}` {$definition}");
            }
        }

        $indexes = [
            'idx_pr_email_used' => "CREATE INDEX idx_pr_email_used ON password_resets (email, used)",
            'idx_pr_grant_hash' => "CREATE INDEX idx_pr_grant_hash ON password_resets (reset_grant_hash)",
        ];
        foreach ($indexes as $idxName => $ddl) {
            $hasIdx = $pdo->query("SHOW INDEX FROM password_resets WHERE Key_name = " . $pdo->quote($idxName))->fetch();
            if (!$hasIdx) {
                $pdo->exec($ddl);
            }
        }
    }

    public static function generateSixDigitOtp(): string {
        return str_pad((string)random_int(0, 999999), 6, '0', STR_PAD_LEFT);
    }

    public static function hashOtp(string $email, string $otp): string {
        return hash('sha256', strtolower(trim($email)) . '|' . trim($otp));
    }

    public static function hashGrant(string $grant): string {
        return hash('sha256', trim($grant));
    }

    public static function isValidOtpFormat(string $otp): bool {
        return (bool)preg_match('/^\d{6}$/', trim($otp));
    }

    /**
     * Checks 60-second resend cooldown and 15-minute request ceiling for an email.
     * Returns ['allowed' => bool, 'message' => ?string, 'retry_after' => int]
     */
    public static function checkRequestRateLimit(PDO $pdo, string $email): array {
        $normalized = strtolower(trim($email));

        $cooldownStmt = $pdo->prepare("
            SELECT resend_available_at
            FROM password_resets
            WHERE LOWER(TRIM(email)) = :email
              AND used = 0
              AND verified_at IS NULL
              AND resend_available_at IS NOT NULL
              AND resend_available_at > NOW()
            ORDER BY id DESC
            LIMIT 1
        ");
        $cooldownStmt->execute([':email' => $normalized]);
        $active = $cooldownStmt->fetch();
        if ($active && !empty($active['resend_available_at'])) {
            $retryAfter = max(1, strtotime((string)$active['resend_available_at']) - time());
            return [
                'allowed' => false,
                'retry_after' => $retryAfter,
                'message' => "Please wait {$retryAfter} seconds before requesting another OTP."
            ];
        }

        $windowStmt = $pdo->prepare("
            SELECT COUNT(*) AS total_recent
            FROM password_resets
            WHERE LOWER(TRIM(email)) = :email
              AND created_at > DATE_SUB(NOW(), INTERVAL 15 MINUTE)
        ");
        $windowStmt->execute([':email' => $normalized]);
        $windowInfo = $windowStmt->fetch();
        if ($windowInfo && (int)$windowInfo['total_recent'] >= self::MAX_REQUESTS_PER_WINDOW) {
            return [
                'allowed' => false,
                'retry_after' => 300,
                'message' => "Too many OTP requests. Please wait a few minutes before trying again."
            ];
        }

        return ['allowed' => true, 'retry_after' => 0, 'message' => null];
    }
}
