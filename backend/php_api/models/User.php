<?php
/**
 * User Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';

class User {
    public ?int $id = null;
    public string $name = '';
    public string $email = '';
    public string $password_hash = '';
    public ?string $auth_token = null;
    public ?string $created_at = null;

    public static function findById(int $id): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("SELECT id, name, email, auth_token, created_at FROM users WHERE id = :id LIMIT 1");
        $stmt->execute([':id' => $id]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function findByEmail(string $email): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("SELECT * FROM users WHERE LOWER(TRIM(email)) = :email LIMIT 1");
        $stmt->execute([':email' => strtolower(trim($email))]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function findByToken(string $token): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("SELECT id, name, email, auth_token, created_at FROM users WHERE auth_token = :t LIMIT 1");
        $stmt->execute([':t' => $token]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function create(string $name, string $email, string $password): array {
        $pdo = Database::getConnection();
        $hash = password_hash($password, PASSWORD_BCRYPT);
        $token = bin2hex(random_bytes(32));

        $stmt = $pdo->prepare("
            INSERT INTO users (name, email, password_hash, auth_token) 
            VALUES (:name, :email, :hash, :token)
        ");
        $stmt->execute([
            ':name'  => trim($name),
            ':email' => strtolower(trim($email)),
            ':hash'  => $hash,
            ':token' => $token
        ]);
        $id = (int)$pdo->lastInsertId();

        // Create default settings for user
        $setStmt = $pdo->prepare("INSERT INTO user_settings (user_id, notifications_enabled, auto_scan_clipboard, dark_mode_enabled) VALUES (:uid, 1, 0, 0)");
        $setStmt->execute([':uid' => $id]);

        self::addSessionToken($id, $token);

        return [
            'id'    => $id,
            'name'  => trim($name),
            'email' => strtolower(trim($email)),
            'token' => $token
        ];
    }

    public static function updateToken(int $id, ?string $token): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("UPDATE users SET auth_token = :token WHERE id = :id");
        return $stmt->execute([':token' => $token, ':id' => $id]);
    }

    public static function addSessionToken(int $id, string $token): bool {
        $pdo = Database::getConnection();
        AuthMiddleware::ensureTokenTable($pdo);
        $stmt = $pdo->prepare("INSERT IGNORE INTO user_tokens (user_id, token) VALUES (:id, :token)");
        $ok = $stmt->execute([':id' => $id, ':token' => $token]);
        $legacy = $pdo->prepare("UPDATE users SET auth_token = COALESCE(auth_token, :token) WHERE id = :id");
        $legacy->execute([':token' => $token, ':id' => $id]);
        return $ok;
    }

    public static function revokeSessionToken(int $id, ?string $token): bool {
        $pdo = Database::getConnection();
        AuthMiddleware::ensureTokenTable($pdo);
        if ($token !== null && $token !== '') {
            $stmt = $pdo->prepare("DELETE FROM user_tokens WHERE user_id = :id AND token = :token");
            $ok = $stmt->execute([':id' => $id, ':token' => $token]);
            $legacy = $pdo->prepare("UPDATE users SET auth_token = NULL WHERE id = :id AND auth_token = :token");
            $legacy->execute([':id' => $id, ':token' => $token]);
            return $ok;
        }
        $stmt = $pdo->prepare("DELETE FROM user_tokens WHERE user_id = :id");
        $ok = $stmt->execute([':id' => $id]);
        $legacy = $pdo->prepare("UPDATE users SET auth_token = NULL WHERE id = :id");
        $legacy->execute([':id' => $id]);
        return $ok;
    }

    public static function updateProfile(int $id, string $name, string $email): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("UPDATE users SET name = :name, email = :email WHERE id = :id");
        return $stmt->execute([
            ':name'  => trim($name),
            ':email' => strtolower(trim($email)),
            ':id'    => $id
        ]);
    }

    public static function updatePassword(int $id, string $newPassword): bool {
        $pdo = Database::getConnection();
        $hash = password_hash($newPassword, PASSWORD_BCRYPT);
        $stmt = $pdo->prepare("UPDATE users SET password_hash = :hash WHERE id = :id");
        return $stmt->execute([':hash' => $hash, ':id' => $id]);
    }

    public static function resetPasswordByEmail(string $email, string $newPassword): bool {
        $pdo = Database::getConnection();
        $hash = password_hash($newPassword, PASSWORD_BCRYPT);
        $stmt = $pdo->prepare("UPDATE users SET password_hash = :hash WHERE LOWER(TRIM(email)) = :email");
        return $stmt->execute([':hash' => $hash, ':email' => strtolower(trim($email))]);
    }
}
