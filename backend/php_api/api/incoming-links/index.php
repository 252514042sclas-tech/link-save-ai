<?php
/**
 * Incoming Links API Endpoint Wrapper
 */

require_once __DIR__ . '/../../controllers/incoming_links.php';

handleCors();

$method = $_SERVER['REQUEST_METHOD'];
$id = isset($_GET['id']) ? (int)$_GET['id'] : null;
$action = isset($_GET['action']) ? trim((string)$_GET['action']) : null;

handleIncomingLinks($method, $id, $action ?: null);
