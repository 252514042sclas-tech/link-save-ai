<?php
/**
 * Saved Links API Endpoint
 * GET    /api/saved -> List saved links
 * POST   /api/saved -> Bookmark / unbookmark
 * DELETE /api/saved/{id} -> Delete bookmark
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../middleware/auth_middleware.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/SavedLink.php';
require_once __DIR__ . '/../../models/Scan.php';

handleCors();

$method = $_SERVER['REQUEST_METHOD'];
$currentUser = AuthMiddleware::getCurrentUser();
$userId = $currentUser ? (int)$currentUser['id'] : 1;

if ($method === 'GET') {
    try {
        $rows = SavedLink::getByUser($userId);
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

    } catch (Exception $e) {
        ResponseHelper::error("Failed to retrieve saved links: " . $e->getMessage(), 500);
    }

} elseif ($method === 'POST') {
    $input = ResponseHelper::getJsonInput();
    $scanId = (int)($input['scan_id'] ?? 0);
    $customTitle = trim($input['custom_title'] ?? '');
    $category = trim($input['category'] ?? 'General');

    if ($scanId <= 0) {
        ResponseHelper::error("Valid scan_id is required.", 400);
    }

    try {
        $scan = Scan::findById($scanId);
        if (!$scan) {
            ResponseHelper::notFound("Scan record not found.");
        }

        $isSaved = SavedLink::toggle($userId, $scanId, $customTitle, $category);
        ResponseHelper::json([
            'scan_id' => (string)$scanId,
            'isSaved' => $isSaved
        ], $isSaved ? "Link saved successfully" : "Bookmark removed successfully", $isSaved ? 201 : 200);

    } catch (Exception $e) {
        ResponseHelper::error("Failed to toggle bookmark: " . $e->getMessage(), 500);
    }

} elseif ($method === 'DELETE') {
    $scanId = (int)($_GET['id'] ?? $_GET['scan_id'] ?? 0);
    if ($scanId <= 0) {
        ResponseHelper::error("Valid ID or scan_id is required.", 400);
    }

    try {
        SavedLink::delete($userId, $scanId);
        ResponseHelper::json(['deleted' => true, 'scan_id' => (string)$scanId], "Bookmark removed successfully");
    } catch (Exception $e) {
        ResponseHelper::error("Failed to delete bookmark: " . $e->getMessage(), 500);
    }
} else {
    ResponseHelper::error("Method not allowed", 405);
}

