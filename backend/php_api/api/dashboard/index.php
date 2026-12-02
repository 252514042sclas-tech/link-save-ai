<?php
/**
 * Dashboard API Endpoint
 * GET /api/dashboard
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../controllers/dashboard.php';

handleCors();
handleDashboard();
