<?php
/**
 * Profile Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleProfile(string $method): void {
    $pdo = Database::getConnection();
    $currentUser = AuthMiddleware::getCurrentUser();
    $headerUserId = $_SERVER['HTTP_X_USER_ID'] ?? null;
    if ($currentUser) {
        $userId = (int)$currentUser['id'];
    } elseif ($headerUserId && is_numeric($headerUserId)) {
        $userId = (int)$headerUserId;
    } else {
        $fallbackStmt = $pdo->query("SELECT id FROM users ORDER BY id DESC LIMIT 1");
        $fallback = $fallbackStmt ? $fallbackStmt->fetch() : null;
        $userId = $fallback ? (int)$fallback['id'] : 1;
    }

    if ($method === 'GET') {
        $stmt = $pdo->prepare("
            SELECT id, name, email, created_at,
                   DATE_FORMAT(created_at, '%M %Y') AS member_since
            FROM users 
            WHERE id = :uid 
            LIMIT 1
        ");
        $stmt->execute([':uid' => $userId]);
        $profile = $stmt->fetch();

        if (!$profile) {
            ResponseHelper::notFound("User profile not found.");
        }

        // Total scans count
        $countStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid");
        $countStmt->execute([':uid' => $userId]);
        $totalScans = (int)$countStmt->fetchColumn();

        // Safe scans count
        $safeStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid AND scan_status = 'Safe'");
        $safeStmt->execute([':uid' => $userId]);
        $safeScans = (int)$safeStmt->fetchColumn();

        // Threat scans count
        $threatStmt = $pdo->prepare("SELECT COUNT(*) FROM scans WHERE user_id = :uid AND scan_status = 'Suspicious'");
        $threatStmt->execute([':uid' => $userId]);
        $threatScans = (int)$threatStmt->fetchColumn();

        // Fetch recent scan history records for user profile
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
            'id'             => (int)$profile['id'],
            'name'           => $profile['name'],
            'email'          => $profile['email'],
            'member_since'   => $profile['member_since'] ?: 'Recently',
            'total_scans'    => $totalScans,
            'safe_scans'     => $safeScans,
            'threat_scans'   => $threatScans,
            'recent_history' => $recentHistory
        ], "Profile retrieved successfully");

    } elseif ($method === 'PUT' || $method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $name = trim($input['name'] ?? '');
        $email = strtolower(trim($input['email'] ?? ''));

        if (empty($name) || empty($email)) {
            ResponseHelper::error("Name and email cannot be empty.");
        }
        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            ResponseHelper::error("Invalid email format.");
        }

        $check = $pdo->prepare("SELECT id FROM users WHERE LOWER(TRIM(email)) = :email AND id != :uid LIMIT 1");
        $check->execute([':email' => $email, ':uid' => $userId]);
        if ($check->fetch()) {
            ResponseHelper::error("This email is already in use by another account.", 409);
        }

        $update = $pdo->prepare("UPDATE users SET name = :name, email = :email WHERE id = :uid");
        $update->execute([':name' => $name, ':email' => $email, ':uid' => $userId]);

        ResponseHelper::json([
            'id'    => $userId,
            'name'  => $name,
            'email' => $email
        ], "Profile updated successfully");
    } else {
        ResponseHelper::error("Method not allowed", 405);
    }
}

