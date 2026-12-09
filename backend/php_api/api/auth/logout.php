<?php
/**
 * Logout API Endpoint
 * POST /api/auth/logout
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';

handleCors();

$user = AuthMiddleware::getCurrentUser();
$token = AuthMiddleware::getCurrentToken();
if ($user) {
    User::revokeSessionToken((int)$user['id'], $token);
}

ResponseHelper::json(null, "Successfully logged out");

