<?php
/**
 * Security Tips API Route Entrypoint
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../../controllers/tips.php';

$method = $_SERVER['REQUEST_METHOD'];
$id = isset($_GET['id']) ? (int)$_GET['id'] : null;

handleTips($method, $id);

