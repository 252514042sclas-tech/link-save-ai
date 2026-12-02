<?php
/**
 * Current User Details API Endpoint
 * GET /api/auth/me
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../services/response_helper.php';

handleCors();

$user = AuthMiddleware::requireAuth();

ResponseHelper::json([
    'id'         => (int)$user['id'],
    'name'       => $user['name'],
    'email'      => $user['email'],
    'created_at' => $user['created_at']
], "User authenticated");

