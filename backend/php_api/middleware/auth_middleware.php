<?php
/**
 * Authentication Middleware (Multi-Device Session Support)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../services/response_helper.php';

class AuthMiddleware {
    private static bool $tokenTableEnsured = false;

    public static function ensureTokenTable(PDO $pdo): void {
        if (self::$tokenTableEnsured) {
            return;
        }
        $pdo->exec("
            CREATE TABLE IF NOT EXISTS user_tokens (
                id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                user_id INT NOT NULL,
                token VARCHAR(64) NOT NULL UNIQUE,
                created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
                KEY idx_user_tokens_uid (user_id),
                CONSTRAINT fk_user_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        ");
        self::$tokenTableEnsured = true;
    }

    public static function getCurrentToken(): ?string {
        return self::getBearerToken();
    }

    public static function getCurrentUser(): ?array {
        $token = self::getBearerToken();
        if (empty($token)) {
            return null;
        }

        try {
            $pdo = Database::getConnection();
            self::ensureTokenTable($pdo);

            // Check multi-session user_tokens table first
            $stmt = $pdo->prepare("
                SELECT u.id, u.name, u.email, ut.token AS auth_token, u.created_at
                FROM user_tokens ut
                INNER JOIN users u ON u.id = ut.user_id
                WHERE ut.token = :token
                LIMIT 1
            ");
            $stmt->execute([':token' => $token]);
            $user = $stmt->fetch();
            if ($user) {
                return $user;
            }

            // Backward-compatible fallback for legacy single-token column
            $legacy = $pdo->prepare("SELECT id, name, email, auth_token, created_at FROM users WHERE auth_token = :token LIMIT 1");
            $legacy->execute([':token' => $token]);
            $row = $legacy->fetch();
            return $row ?: null;
        } catch (Exception $e) {
            return null;
        }
    }

    public static function requireAuth(): array {
        $user = self::getCurrentUser();
        if ($user === null) {
            ResponseHelper::unauthorized("Authentication required. Please provide a valid Bearer token.");
        }
        return $user;
    }

    private static function getBearerToken(): ?string {
        $headers = self::getAuthorizationHeader();
        if (!empty($headers)) {
            if (preg_match('/Bearer\s(\S+)/', $headers, $matches)) {
                return $matches[1];
            }
            return trim($headers);
        }
        return $_GET['auth_token'] ?? null;
    }

    private static function getAuthorizationHeader(): ?string {
        if (isset($_SERVER['Authorization'])) {
            return trim($_SERVER['Authorization']);
        }
        if (isset($_SERVER['HTTP_AUTHORIZATION'])) {
            return trim($_SERVER['HTTP_AUTHORIZATION']);
        }
        if (isset($_SERVER['HTTP_X_AUTH_TOKEN'])) {
            return trim($_SERVER['HTTP_X_AUTH_TOKEN']);
        }
        if (function_exists('apache_request_headers')) {
            $requestHeaders = apache_request_headers();
            if (isset($requestHeaders['Authorization'])) {
                return trim($requestHeaders['Authorization']);
            }
            if (isset($requestHeaders['authorization'])) {
                return trim($requestHeaders['authorization']);
            }
            if (isset($requestHeaders['X-Auth-Token'])) {
                return trim($requestHeaders['X-Auth-Token']);
            }
        }
        return null;
    }
}
