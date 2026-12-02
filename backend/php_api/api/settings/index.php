<?php
/**
 * Settings API Endpoint
 * GET /api/settings
 * PUT /api/settings
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/UserSettings.php';

handleCors();

$method = $_SERVER['REQUEST_METHOD'];
$currentUser = AuthMiddleware::getCurrentUser();
$userId = $currentUser ? (int)$currentUser['id'] : 1;

if ($method === 'GET') {
    try {
        $settings = UserSettings::getByUser($userId);
        ResponseHelper::json([
            'notifications_enabled' => (bool)$settings['notifications_enabled'],
            'auto_scan_clipboard'   => (bool)$settings['auto_scan_clipboard'],
            'dark_mode_enabled'     => (bool)$settings['dark_mode_enabled']
        ], "Settings retrieved successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Failed to retrieve settings: " . $e->getMessage(), 500);
    }

} elseif ($method === 'PUT' || $method === 'POST') {
    $input = ResponseHelper::getJsonInput();
    
    $notif = isset($input['notifications_enabled']) ? (bool)$input['notifications_enabled'] : null;
    $autoScan = isset($input['auto_scan_clipboard']) ? (bool)$input['auto_scan_clipboard'] : null;
    $darkMode = isset($input['dark_mode_enabled']) ? (bool)$input['dark_mode_enabled'] : null;

    try {
        $updated = UserSettings::update($userId, $notif, $autoScan, $darkMode);
        ResponseHelper::json([
            'notifications_enabled' => (bool)$updated['notifications_enabled'],
            'auto_scan_clipboard'   => (bool)$updated['auto_scan_clipboard'],
            'dark_mode_enabled'     => (bool)$updated['dark_mode_enabled']
        ], "Settings updated successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Failed to update settings: " . $e->getMessage(), 500);
    }
} else {
    ResponseHelper::error("Method not allowed", 405);
}

