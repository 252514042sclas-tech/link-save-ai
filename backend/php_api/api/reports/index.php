<?php
/**
 * Reports API Endpoint
 * GET  /api/reports -> Retrieve user's submitted reports ("My Reports")
 * POST /api/reports -> Submit a suspicious URL report (status starts as 'Submitted')
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../controllers/reports.php';

handleCors();
handleReports($_SERVER['REQUEST_METHOD']);
