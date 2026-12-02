<?php
/**
 * Settings Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleSettings(string $method): void {
    $pdo = Database::getConnection();
    $currentUser = AuthMiddleware::getCurrentUser();
    $userId = $currentUser ? (int)$currentUser['id'] : 1;

    if ($method === 'GET') {
        $stmt = $pdo->prepare("SELECT notifications_enabled, auto_scan_clipboard, dark_mode_enabled FROM user_settings WHERE user_id = :uid LIMIT 1");
        $stmt->execute([':uid' => $userId]);
        $settings = $stmt->fetch();

        if (!$settings) {
            $settings = ['notifications_enabled' => 1, 'auto_scan_clipboard' => 0, 'dark_mode_enabled' => 0];
        }

        ResponseHelper::json([
            'notifications_enabled' => (bool)$settings['notifications_enabled'],
            'auto_scan_clipboard'   => (bool)$settings['auto_scan_clipboard'],
            'dark_mode_enabled'     => (bool)$settings['dark_mode_enabled']
        ], "Settings retrieved successfully");

    } elseif ($method === 'PUT' || $method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $notif = isset($input['notifications_enabled']) ? ($input['notifications_enabled'] ? 1 : 0) : null;
        $autoScan = isset($input['auto_scan_clipboard']) ? ($input['auto_scan_clipboard'] ? 1 : 0) : null;
        $darkMode = isset($input['dark_mode_enabled']) ? ($input['dark_mode_enabled'] ? 1 : 0) : null;

        $stmt = $pdo->prepare("
            INSERT INTO user_settings (user_id, notifications_enabled, auto_scan_clipboard, dark_mode_enabled)
            VALUES (:uid, COALESCE(:n, 1), COALESCE(:a, 0), COALESCE(:d, 0))
            ON DUPLICATE KEY UPDATE
                notifications_enabled = COALESCE(:n_up, notifications_enabled),
                auto_scan_clipboard   = COALESCE(:a_up, auto_scan_clipboard),
                dark_mode_enabled     = COALESCE(:d_up, dark_mode_enabled)
        ");

        $stmt->execute([
            ':uid'  => $userId,
            ':n'    => $notif,
            ':a'    => $autoScan,
            ':d'    => $darkMode,
            ':n_up' => $notif,
            ':a_up' => $autoScan,
            ':d_up' => $darkMode
        ]);

        $fetch = $pdo->prepare("SELECT notifications_enabled, auto_scan_clipboard, dark_mode_enabled FROM user_settings WHERE user_id = :uid LIMIT 1");
        $fetch->execute([':uid' => $userId]);
        $res = $fetch->fetch();

        ResponseHelper::json([
            'notifications_enabled' => (bool)$res['notifications_enabled'],
            'auto_scan_clipboard'   => (bool)$res['auto_scan_clipboard'],
            'dark_mode_enabled'     => (bool)$res['dark_mode_enabled']
        ], "Settings updated successfully");
    } else {
        ResponseHelper::error("Method not allowed", 405);
    }
}

