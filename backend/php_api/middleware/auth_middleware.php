<?php
/**
 * Authentication Middleware
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../services/response_helper.php';

class AuthMiddleware {
    public static function getCurrentUser(): ?array {
        $token = self::getBearerToken();
        if (empty($token)) {
            return null;
        }

        try {
            $pdo = Database::getConnection();
            $stmt = $pdo->prepare("SELECT id, name, email, auth_token, created_at FROM users WHERE auth_token = :token LIMIT 1");
            $stmt->execute([':token' => $token]);
            $user = $stmt->fetch();
            return $user ?: null;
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

