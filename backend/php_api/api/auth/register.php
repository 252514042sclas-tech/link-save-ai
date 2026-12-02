<?php
/**
 * Register API Endpoint
 * POST /api/auth/register
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$name = trim((string)($input['name'] ?? ''));
$email = strtolower(trim((string)($input['email'] ?? '')));
$password = (string)($input['password'] ?? '');

if ($name === '' || $email === '' || $password === '') {
    ResponseHelper::error("Name, email, and password are required.", 400);
}

if (!Validator::email($email)) {
    ResponseHelper::error("Invalid email address format.", 400);
}

$passwordErrors = [];
if (!Validator::isStrongPassword($password, $passwordErrors)) {
    ResponseHelper::error(
        "Please enter a strong password. " . implode(" ", $passwordErrors),
        422
    );
}

try {
    if (User::findByEmail($email)) {
        ResponseHelper::error("An account with this email address already exists.", 409);
    }

    $result = User::create($name, $email, $password);
    ResponseHelper::json([
        'user' => [
            'id'    => $result['id'],
            'name'  => $result['name'],
            'email' => $result['email']
        ],
        'token' => $result['token']
    ], "Account created successfully", 201);

} catch (Exception $e) {
    ResponseHelper::error("Registration error: " . $e->getMessage(), 500);
}
