<?php
/**
 * Scans API Endpoint
 * POST   /api/scans -> Scan new URL
 * GET    /api/scans -> List scan history
 * DELETE /api/scans -> Clear scan history
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../controllers/scans.php';

handleCors();
$scanId = isset($_GET['id']) && is_numeric($_GET['id']) ? (int)$_GET['id'] : null;
handleScans($_SERVER['REQUEST_METHOD'], $scanId);
