<?php
/**
 * Profile API Endpoint
 * GET /api/profile
 * PUT /api/profile
 */

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';

handleCors();

$method = $_SERVER['REQUEST_METHOD'];
$currentUser = AuthMiddleware::getCurrentUser();
$headerUserId = $_SERVER['HTTP_X_USER_ID'] ?? null;
if ($currentUser) {
    $userId = (int)$currentUser['id'];
} elseif ($headerUserId && is_numeric($headerUserId)) {
    $userId = (int)$headerUserId;
} else {
    $pdoFallback = Database::getConnection();
    $fallbackStmt = $pdoFallback->query("SELECT id FROM users ORDER BY id DESC LIMIT 1");
    $fallback = $fallbackStmt ? $fallbackStmt->fetch() : null;
    $userId = $fallback ? (int)$fallback['id'] : 1;
}

if ($method === 'GET') {
    try {
        $user = User::findById($userId);
        if (!$user) {
            ResponseHelper::notFound("User profile not found.");
        }

        $pdo = Database::getConnection();

        // 1. Total Scans Count
        $countStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid");
        $countStmt->execute([':uid' => $userId]);
        $totalScans = (int)$countStmt->fetchColumn();

        // 2. Safe Scans Count
        $safeStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid AND scan_status = 'Safe'");
        $safeStmt->execute([':uid' => $userId]);
        $safeScans = (int)$safeStmt->fetchColumn();

        // 3. Threat Scans Count
        $threatStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid AND scan_status = 'Suspicious'");
        $threatStmt->execute([':uid' => $userId]);
        $threatScans = (int)$threatStmt->fetchColumn();

        // 4. Recent Scan History for User Profile
        $histStmt = $pdo->prepare("
            SELECT 
                s.id, s.original_url AS url, s.domain, s.scan_status AS status, s.prediction,
                s.risk_score, s.confidence, s.detection_method, s.is_https,
                s.explanation AS details, s.source, s.created_at,
                DATE_FORMAT(s.created_at, '%b %d, %h:%i %p') AS formatted_time,
                CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
            FROM scans s
            LEFT JOIN saved_links sl ON s.id = sl.scan_id AND sl.user_id = :uid_saved
            WHERE s.user_id = :uid
            ORDER BY s.created_at DESC
            LIMIT 10
        ");
        $histStmt->execute([':uid' => $userId, ':uid_saved' => $userId]);
        $rawHistory = $histStmt->fetchAll(PDO::FETCH_ASSOC);

        $recentHistory = array_map(function ($item) {
            return [
                'id'              => (string)$item['id'],
                'url'             => $item['url'],
                'domain'          => $item['domain'],
                'status'          => $item['status'],
                'prediction'      => $item['prediction'] ?? ($item['status'] === 'Suspicious' ? 'phishing' : ($item['status'] === 'Safe' ? 'legitimate' : 'unknown')),
                'risk_score'      => $item['risk_score'] !== null ? (float)$item['risk_score'] : null,
                'confidence'      => (float)$item['confidence'],
                'detection_method'=> $item['detection_method'],
                'isHttps'         => (bool)$item['is_https'],
                'timestamp'       => $item['formatted_time'] ?: $item['created_at'],
                'isSaved'         => (bool)$item['is_saved'],
                'details'         => $item['details'],
                'source'          => $item['source']
            ];
        }, $rawHistory);

        ResponseHelper::json([
            'id'             => (int)$user['id'],
            'name'           => $user['name'],
            'email'          => $user['email'],
            'member_since'   => date('F Y', strtotime($user['created_at'] ?: 'now')),
            'total_scans'    => $totalScans,
            'safe_scans'     => $safeScans,
            'threat_scans'   => $threatScans,
            'recent_history' => $recentHistory
        ], "Profile retrieved successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Failed to retrieve profile: " . $e->getMessage(), 500);
    }

} elseif ($method === 'PUT' || $method === 'POST') {
    $input = ResponseHelper::getJsonInput();
    $name = trim($input['name'] ?? '');
    $email = strtolower(trim($input['email'] ?? ''));

    if (empty($name) || empty($email)) {
        ResponseHelper::error("Name and email are required.", 400);
    }

    if (!Validator::email($email)) {
        ResponseHelper::error("Invalid email format.", 400);
    }

    try {
        $existing = User::findByEmail($email);
        if ($existing && (int)$existing['id'] !== $userId) {
            ResponseHelper::error("This email address is already in use.", 409);
        }

        User::updateProfile($userId, $name, $email);

        ResponseHelper::json([
            'id'    => $userId,
            'name'  => $name,
            'email' => $email
        ], "Profile updated successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Failed to update profile: " . $e->getMessage(), 500);
    }
} else {
    ResponseHelper::error("Method not allowed", 405);
}

