<?php
/**
 * Notifications API Route Entrypoint
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../../controllers/notifications.php';

$method = $_SERVER['REQUEST_METHOD'];
$id = isset($_GET['id']) ? (int)$_GET['id'] : null;
$action = $_GET['action'] ?? null;

handleNotifications($method, $id, $action);

