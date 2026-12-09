<?php
/**
 * Login API Endpoint
 * POST /api/auth/login
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/security.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$email = strtolower(trim((string)($input['email'] ?? '')));
$password = (string)($input['password'] ?? '');

if ($email === '' || $password === '') {
    ResponseHelper::error("Email and password are required.", 400);
}

try {
    $user = User::findByEmail($email);
    if (!$user || !Security::verifyPassword($password, $user['password_hash'])) {
        ResponseHelper::error("Invalid email address or password.", 401);
    }

    // Issue a distinct session token per login so Web and Android remain independent
    $token = Security::generateToken();
    User::addSessionToken((int)$user['id'], $token);

    ResponseHelper::json([
        'user' => [
            'id'    => (int)$user['id'],
            'name'  => $user['name'],
            'email' => $user['email']
        ],
        'token' => $token
    ], "Login successful");

} catch (Exception $e) {
    ResponseHelper::error("Login failed: " . $e->getMessage(), 500);
}

