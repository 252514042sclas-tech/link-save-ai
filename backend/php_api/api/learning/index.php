<?php
/**
 * Learning Center API Route Entrypoint
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../../controllers/learning.php';

$method = $_SERVER['REQUEST_METHOD'];
$id = isset($_GET['id']) ? (int)$_GET['id'] : null;

handleLearning($method, $id);

