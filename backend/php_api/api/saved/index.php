<?php
/**
 * Saved Links API Endpoint
 * GET    /api/saved -> List saved links
 * POST   /api/saved -> Bookmark / unbookmark
 * DELETE /api/saved/{id} -> Delete bookmark
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../controllers/saved.php';

handleCors();
$scanId = isset($_GET['id']) && is_numeric($_GET['id']) ? (int)$_GET['id'] : null;
handleSaved($_SERVER['REQUEST_METHOD'], $scanId);
