<?php
/**
 * Saved Links Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleSaved(string $method, ?int $savedOrScanId = null): void {
    $pdo = Database::getConnection();
    $currentUser = AuthMiddleware::getCurrentUser();
    $userId = $currentUser ? (int)$currentUser['id'] : 1;

    if ($method === 'GET') {
        $sql = "
            SELECT 
                sl.id AS saved_id, sl.custom_title, sl.category, sl.created_at AS saved_at,
                s.id AS scan_id, s.original_url AS url, s.domain, s.scan_status AS status,
                s.risk_score, s.confidence, s.detection_method, s.is_https,
                s.explanation AS details, s.source,
                DATE_FORMAT(sl.created_at, '%b %d, %h:%i %p') AS formatted_time
            FROM saved_links sl
            INNER JOIN scans s ON sl.scan_id = s.id
            WHERE sl.user_id = :uid
            ORDER BY sl.created_at DESC
        ";
        $stmt = $pdo->prepare($sql);
        $stmt->execute([':uid' => $userId]);
        $rows = $stmt->fetchAll();

        $items = array_map(function ($row) {
            return [
                'id'              => (string)$row['scan_id'],
                'saved_id'        => (int)$row['saved_id'],
                'url'             => $row['url'],
                'domain'          => $row['domain'],
                'status'          => $row['status'],
                'risk_score'      => $row['risk_score'] !== null ? (float)$row['risk_score'] : null,
                'confidence'      => (float)$row['confidence'],
                'detection_method'=> $row['detection_method'],
                'isHttps'         => (bool)$row['is_https'],
                'timestamp'       => $row['formatted_time'] ?: $row['saved_at'],
                'isSaved'         => true,
                'details'         => $row['details'],
                'custom_title'    => $row['custom_title'],
                'category'        => $row['category']
            ];
        }, $rows);

        ResponseHelper::json($items, "Saved links retrieved successfully");

    } elseif ($method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $scanId = (int)($input['scan_id'] ?? 0);
        $customTitle = trim($input['custom_title'] ?? '');
        $category = trim($input['category'] ?? 'General');

        if ($scanId <= 0) {
            ResponseHelper::error("Valid scan_id is required.", 400);
        }

        $checkScan = $pdo->prepare("SELECT id, domain FROM scans WHERE id = :id LIMIT 1");
        $checkScan->execute([':id' => $scanId]);
        $scan = $checkScan->fetch();
        if (!$scan) {
            ResponseHelper::notFound("Scan record not found.");
        }

        $checkSaved = $pdo->prepare("SELECT id FROM saved_links WHERE user_id = :uid AND scan_id = :sid LIMIT 1");
        $checkSaved->execute([':uid' => $userId, ':sid' => $scanId]);
        $existing = $checkSaved->fetch();

        if ($existing) {
            $delStmt = $pdo->prepare("DELETE FROM saved_links WHERE id = :id");
            $delStmt->execute([':id' => $existing['id']]);
            ResponseHelper::json(['scan_id' => (string)$scanId, 'isSaved' => false], "Bookmark removed successfully");
        } else {
            $insStmt = $pdo->prepare("INSERT INTO saved_links (user_id, scan_id, custom_title, category) VALUES (:uid, :sid, :title, :cat)");
            $insStmt->execute([
                ':uid'   => $userId,
                ':sid'   => $scanId,
                ':title' => $customTitle ?: $scan['domain'],
                ':cat'   => $category ?: 'General'
            ]);
            ResponseHelper::json(['scan_id' => (string)$scanId, 'isSaved' => true], "Link saved successfully", 201);
        }

    } elseif ($method === 'DELETE') {
        $scanId = $savedOrScanId ?: (int)($_GET['scan_id'] ?? $_GET['id'] ?? 0);
        if ($scanId <= 0) {
            ResponseHelper::error("Valid ID or scan_id is required.", 400);
        }

        $stmt = $pdo->prepare("DELETE FROM saved_links WHERE user_id = :uid AND (scan_id = :sid OR id = :id)");
        $stmt->execute([':uid' => $userId, ':sid' => $scanId, ':id' => $scanId]);

        ResponseHelper::json(['deleted' => true, 'scan_id' => (string)$scanId], "Bookmark removed successfully");
    } else {
        ResponseHelper::error("Method not allowed", 405);
    }
}

