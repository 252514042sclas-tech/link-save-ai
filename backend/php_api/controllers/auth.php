<?php
/**
 * Auth Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleAuth(string $action, string $method): void {
    $pdo = Database::getConnection();

    if ($action === 'register' && $method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $name = trim($input['name'] ?? '');
        $email = strtolower(trim($input['email'] ?? ''));
        $password = $input['password'] ?? '';

        if (empty($name) || empty($email) || empty($password)) {
            ResponseHelper::error("Name, email, and password are required.");
        }
        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            ResponseHelper::error("Please provide a valid email address.");
        }
        if (strlen($password) < 8) {
            ResponseHelper::error("Password must be at least 8 characters long.");
        }
        if (!preg_match('/[A-Z]/', $password)) {
            ResponseHelper::error("Password must contain at least one uppercase letter.");
        }
        if (!preg_match('/[a-z]/', $password)) {
            ResponseHelper::error("Password must contain at least one lowercase letter.");
        }
        if (!preg_match('/[0-9]/', $password)) {
            ResponseHelper::error("Password must contain at least one number.");
        }
        if (!preg_match('/[!@#$%^&*?_\-]/', $password)) {
            ResponseHelper::error("Password must contain at least one special character (!@#$%^&*?_-).");
        }

        $checkStmt = $pdo->prepare("SELECT id FROM users WHERE LOWER(TRIM(email)) = :email LIMIT 1");
        $checkStmt->execute([':email' => $email]);
        if ($checkStmt->fetch()) {
            ResponseHelper::error("An account with this email address already exists.", 409);
        }

        $passwordHash = password_hash($password, PASSWORD_BCRYPT);
        $authToken = bin2hex(random_bytes(32));

        $pdo->beginTransaction();
        try {
            AuthMiddleware::ensureTokenTable($pdo);
            $insertStmt = $pdo->prepare("INSERT INTO users (name, email, password_hash, auth_token) VALUES (:name, :email, :hash, :token)");
            $insertStmt->execute([':name' => $name, ':email' => $email, ':hash' => $passwordHash, ':token' => $authToken]);
            $userId = (int)$pdo->lastInsertId();

            $pdo->prepare("INSERT INTO user_tokens (user_id, token) VALUES (:uid, :token)")
                ->execute([':uid' => $userId, ':token' => $authToken]);

            $settingsStmt = $pdo->prepare("INSERT INTO user_settings (user_id, notifications_enabled, auto_scan_clipboard, dark_mode_enabled) VALUES (:uid, 1, 0, 0)");
            $settingsStmt->execute([':uid' => $userId]);

            $pdo->commit();
            ResponseHelper::json([
                'user' => ['id' => $userId, 'name' => $name, 'email' => $email],
                'token' => $authToken
            ], "Account created successfully", 201);
        } catch (Exception $e) {
            $pdo->rollBack();
            ResponseHelper::error("Registration error: " . $e->getMessage(), 500);
        }

    } elseif ($action === 'login' && $method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $email = strtolower(trim($input['email'] ?? ''));
        $password = $input['password'] ?? '';

        if (empty($email) || empty($password)) {
            ResponseHelper::error("Email and password are required.");
        }

        $stmt = $pdo->prepare("SELECT id, name, email, password_hash, auth_token FROM users WHERE LOWER(TRIM(email)) = :email LIMIT 1");
        $stmt->execute([':email' => $email]);
        $user = $stmt->fetch();

        if (!$user || !password_verify($password, $user['password_hash'])) {
            ResponseHelper::error("Invalid email address or password.", 401);
        }

        AuthMiddleware::ensureTokenTable($pdo);
        $token = bin2hex(random_bytes(32));
        $pdo->prepare("INSERT INTO user_tokens (user_id, token) VALUES (:uid, :token)")
            ->execute([':uid' => $user['id'], ':token' => $token]);

        if (empty($user['auth_token'])) {
            $pdo->prepare("UPDATE users SET auth_token = :t WHERE id = :id")
                ->execute([':t' => $token, ':id' => $user['id']]);
        }

        ResponseHelper::json([
            'user' => ['id' => (int)$user['id'], 'name' => $user['name'], 'email' => $user['email']],
            'token' => $token
        ], "Login successful");

    } elseif ($action === 'logout') {
        AuthMiddleware::ensureTokenTable($pdo);
        $currentToken = AuthMiddleware::getCurrentToken();
        $user = AuthMiddleware::getCurrentUser();
        if ($user && !empty($currentToken)) {
            $pdo->prepare("DELETE FROM user_tokens WHERE user_id = :id AND token = :token")
                ->execute([':id' => $user['id'], ':token' => $currentToken]);
            $pdo->prepare("UPDATE users SET auth_token = NULL WHERE id = :id AND auth_token = :token")
                ->execute([':id' => $user['id'], ':token' => $currentToken]);
        }
        ResponseHelper::json(null, "Successfully logged out");

    } elseif ($action === 'me' && $method === 'GET') {
        $user = AuthMiddleware::requireAuth();
        ResponseHelper::json([
            'id' => (int)$user['id'],
            'name' => $user['name'],
            'email' => $user['email'],
            'created_at' => $user['created_at']
        ], "User authenticated");

    } else {
        ResponseHelper::error("Method not allowed", 405);
    }
}

