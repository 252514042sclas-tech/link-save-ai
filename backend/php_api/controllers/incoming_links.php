<?php
/**
 * Incoming Links Controller (Notification-Captured Links Queue + Scan + Save + Delete)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../models/IncomingLink.php';
require_once __DIR__ . '/../models/SavedLink.php';
require_once __DIR__ . '/../controllers/scans.php';
require_once __DIR__ . '/../services/url_analyzer.php';
require_once __DIR__ . '/../services/response_helper.php';
require_once __DIR__ . '/../utils/validator.php';

function formatIncomingLinkRow(array $row): array {
    $features = null;
    if (!empty($row['features_json'])) {
        $decoded = json_decode($row['features_json'], true);
        if (is_array($decoded)) {
            $features = $decoded;
        }
    }

    $xaiReasons = [];
    if (!empty($row['xai_reasons_json'])) {
        $decodedXai = json_decode($row['xai_reasons_json'], true);
        if (is_array($decodedXai)) {
            $xaiReasons = $decodedXai;
        }
    }

    if ($row['scan_status'] === 'Safe' && is_array($features) && empty($xaiReasons)) {
        $xaiReasons = UrlAnalyzer::buildSafeVerificationChecks($features);
    }

    return [
        'id'                    => (int)$row['id'],
        'scan_id'               => isset($row['scan_id']) && $row['scan_id'] !== null ? (int)$row['scan_id'] : null,
        'url'                   => $row['url'],
        'normalized_url'        => $row['normalized_url'],
        'domain'                => $row['domain'],
        'source_app'            => $row['source_app'],
        'package_name'          => $row['package_name'],
        'status'                => $row['scan_status'],
        'prediction'            => $row['prediction'],
        'risk_score'            => $row['risk_score'] !== null ? (float)$row['risk_score'] : null,
        'confidence'            => $row['confidence'] !== null ? (float)$row['confidence'] : null,
        'confidence_calibrated' => !empty($row['confidence_calibrated']),
        'detection_method'      => $row['detection_method'],
        'isHttps'               => !empty($row['is_https']),
        'explanation'           => $row['explanation'],
        'features'              => $features,
        'xai_reasons'           => $xaiReasons,
        'isSaved'               => !empty($row['is_saved']),
        'received_at'           => $row['formatted_received_at'] ?: $row['received_at'],
        'received_at_iso'       => $row['received_at'],
        'scanned_at'            => $row['formatted_scanned_at'] ?: $row['scanned_at']
    ];
}

function validateIncomingHttpUrl(string $rawUrl): array {
    $trimmed = trim($rawUrl);
    if ($trimmed === '') {
        return ['valid' => false, 'error' => 'URL is required.'];
    }
    if (strlen($trimmed) > 2048) {
        return ['valid' => false, 'error' => 'URL exceeds maximum allowed length (2048 characters).'];
    }
    if (preg_match('/[\s\x00-\x1F\x7F]/', $trimmed)) {
        return ['valid' => false, 'error' => 'URL contains invalid whitespace or control characters.'];
    }
    if (!preg_match('#^https?://#i', $trimmed)) {
        return ['valid' => false, 'error' => 'Only HTTP and HTTPS URLs are permitted for Incoming Links monitoring.'];
    }

    $parsed = parse_url($trimmed);
    if ($parsed === false || empty($parsed['host'])) {
        return ['valid' => false, 'error' => 'Malformed URL syntax or missing hostname.'];
    }

    $host = strtolower($parsed['host']);
    if (!str_contains($host, '.') && !filter_var(trim($host, '[]'), FILTER_VALIDATE_IP)) {
        return ['valid' => false, 'error' => 'URL must contain a valid domain or IP host.'];
    }

    if (!filter_var($trimmed, FILTER_VALIDATE_URL)) {
        return ['valid' => false, 'error' => 'URL failed strict format validation.'];
    }

    // Reject internal / loopback SSRF targets at ingestion boundary
    $cleanHost = trim($host, '[]');
    if (UrlAnalyzer::isPrivateIp($cleanHost)) {
        return ['valid' => false, 'error' => 'Internal, loopback, or private-network URLs are blocked by SSRF protection.'];
    }

    $scheme = strtolower($parsed['scheme'] ?? 'http');
    $normalized = $trimmed;

    return [
        'valid'      => true,
        'url'        => $trimmed,
        'normalized' => $normalized,
        'domain'     => $host,
        'is_https'   => ($scheme === 'https')
    ];
}

function handleIncomingLinks(string $method, ?int $linkId = null, ?string $action = null): void {
    $pdo = Database::getConnection();
    $currentUser = AuthMiddleware::requireAuth();
    $userId = (int)$currentUser['id'];

    // Collection routes: /api/incoming-links
    if ($linkId === null || $linkId <= 0) {
        if ($method === 'GET') {
            $status = trim($_GET['status'] ?? 'All');
            $search = trim($_GET['search'] ?? '');
            $limit = max(1, min(300, (int)($_GET['limit'] ?? 150)));

            $rows = IncomingLink::getByUser($pdo, $userId, $status, $search, $limit);
            $items = array_map('formatIncomingLinkRow', $rows);
            $pendingCount = IncomingLink::countPendingByUser($pdo, $userId);

            ResponseHelper::json([
                'total'         => count($items),
                'pending_count' => $pendingCount,
                'items'         => $items
            ], 'Incoming links retrieved successfully');
            return;
        }

        if ($method === 'POST') {
            $input = ResponseHelper::getJsonInput();
            $rawUrl = (string)($input['url'] ?? '');
            $sourceAppRaw = trim((string)($input['source_app'] ?? $input['source'] ?? 'Notification'));
            $packageNameRaw = trim((string)($input['package_name'] ?? ''));

            $validation = validateIncomingHttpUrl($rawUrl);
            if (empty($validation['valid'])) {
                ResponseHelper::error($validation['error'] ?? 'Invalid URL.', 400);
            }

            // Strictly sanitize metadata and never store private notification bodies
            $sourceApp = Validator::sanitize($sourceAppRaw !== '' ? $sourceAppRaw : 'Notification');
            $sourceApp = substr($sourceApp, 0, 100);
            $packageName = $packageNameRaw !== '' ? substr(Validator::sanitize($packageNameRaw), 0, 150) : null;

            $res = IncomingLink::createOrTouch(
                $pdo,
                $userId,
                $validation['url'],
                $validation['normalized'],
                $validation['domain'],
                $sourceApp,
                $packageName,
                (bool)$validation['is_https']
            );

            $formatted = formatIncomingLinkRow($res['item']);
            $statusCode = !empty($res['duplicate']) ? 200 : 201;
            $message = !empty($res['duplicate'])
                ? 'Duplicate URL updated with latest timestamp.'
                : 'Incoming link stored as Pending verification.';

            ResponseHelper::json([
                'duplicate' => !empty($res['duplicate']),
                'item'      => $formatted
            ], $message, $statusCode);
            return;
        }

        if ($method === 'DELETE') {
            $deletedCount = IncomingLink::clearAllForUser($pdo, $userId);
            ResponseHelper::json(['deleted' => $deletedCount], 'All incoming links cleared successfully');
            return;
        }

        ResponseHelper::error('Method not allowed', 405);
        return;
    }

    // Item-level routes: /api/incoming-links/{id}[/{action}]
    $existing = IncomingLink::findByIdForUser($pdo, $linkId, $userId);
    if (!$existing) {
        ResponseHelper::notFound("Incoming link #$linkId not found.");
    }

    if ($action === 'scan' && $method === 'POST') {
        try {
            $scanPayload = executeAndPersistUrlScan(
                $pdo,
                $userId,
                $existing['url'],
                $existing['source_app'] ?: 'Incoming Notification'
            );
            $updated = IncomingLink::updateScanResult($pdo, $linkId, $userId, $scanPayload);
            ResponseHelper::json([
                'item' => formatIncomingLinkRow($updated),
                'scan' => $scanPayload
            ], 'Incoming link analyzed using Linear SVM (ONNX)');
        } catch (Throwable $e) {
            ResponseHelper::error('Failed to analyze incoming link: ' . $e->getMessage(), 500);
        }
        return;
    }

    if ($action === 'save' && $method === 'POST') {
        $scanId = isset($existing['scan_id']) && $existing['scan_id'] !== null ? (int)$existing['scan_id'] : 0;
        if ($scanId <= 0) {
            // Execute real ML verification before persisting to Saved Links FK
            $scanPayload = executeAndPersistUrlScan(
                $pdo,
                $userId,
                $existing['url'],
                $existing['source_app'] ?: 'Incoming Notification'
            );
            $existing = IncomingLink::updateScanResult($pdo, $linkId, $userId, $scanPayload);
            $scanId = isset($scanPayload['id']) ? (int)$scanPayload['id'] : 0;
        }

        if ($scanId <= 0) {
            ResponseHelper::error('Unable to resolve scan record for saving.', 500);
        }

        $input = ResponseHelper::getJsonInput();
        $customTitle = trim((string)($input['custom_title'] ?? ($existing['source_app'] . ': ' . $existing['domain'])));
        $category = trim((string)($input['category'] ?? 'Incoming Link'));

        $isSaved = SavedLink::toggle($userId, $scanId, substr($customTitle, 0, 255), substr($category, 0, 50));
        $refreshed = IncomingLink::findByIdForUser($pdo, $linkId, $userId);

        ResponseHelper::json([
            'id'      => $linkId,
            'scan_id' => $scanId,
            'isSaved' => $isSaved,
            'item'    => $refreshed ? formatIncomingLinkRow($refreshed) : null
        ], $isSaved ? 'Incoming link saved to Saved Links.' : 'Incoming link removed from Saved Links.');
        return;
    }

    if ($action === null && $method === 'DELETE') {
        IncomingLink::deleteByIdForUser($pdo, $linkId, $userId);
        ResponseHelper::json(['id' => $linkId], 'Incoming link deleted successfully');
        return;
    }

    if ($action === null && $method === 'GET') {
        ResponseHelper::json(formatIncomingLinkRow($existing), 'Incoming link retrieved successfully');
        return;
    }

    ResponseHelper::error('Method not allowed or invalid action', 405);
}
