<?php
/**
 * Profile API Endpoint
 * GET /api/profile
 * PUT /api/profile
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../controllers/profile.php';

handleCors();
handleProfile($_SERVER['REQUEST_METHOD']);
