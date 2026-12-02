<?php
/**
 * Dashboard Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleDashboard(): void {
    $pdo = Database::getConnection();
    $currentUser = AuthMiddleware::getCurrentUser();
    $userId = $currentUser ? (int)$currentUser['id'] : null;

    $userCondition = $userId !== null ? "WHERE user_id = :uid" : "";
    $params = $userId !== null ? [':uid' => $userId] : [];

    $statsSql = "
        SELECT 
            COUNT(*) AS total_scans,
            SUM(CASE WHEN scan_status IN ('Safe', 'Legitimate') THEN 1 ELSE 0 END) AS safe_scans,
            SUM(CASE WHEN scan_status IN ('Suspicious', 'Phishing') THEN 1 ELSE 0 END) AS suspicious_scans,
            SUM(CASE WHEN scan_status NOT IN ('Safe', 'Legitimate', 'Suspicious', 'Phishing') OR scan_status IS NULL THEN 1 ELSE 0 END) AS unverified_scans,
            SUM(CASE WHEN DATE(created_at) = CURDATE() THEN 1 ELSE 0 END) AS today_scans,
            SUM(CASE WHEN created_at >= (NOW() - INTERVAL 7 DAY) THEN 1 ELSE 0 END) AS week_scans,
            SUM(CASE WHEN is_https = 1 THEN 1 ELSE 0 END) AS https_scans
        FROM scans
        $userCondition
    ";
    $statsStmt = $pdo->prepare($statsSql);
    $statsStmt->execute($params);
    $stats = $statsStmt->fetch() ?: [
        'total_scans' => 0, 'safe_scans' => 0, 'suspicious_scans' => 0,
        'unverified_scans' => 0, 'today_scans' => 0, 'week_scans' => 0, 'https_scans' => 0
    ];

    $savedSql = "SELECT COUNT(*) FROM saved_links " . ($userId !== null ? "WHERE user_id = :uid" : "");
    $savedStmt = $pdo->prepare($savedSql);
    $savedStmt->execute($params);
    $savedCount = (int)$savedStmt->fetchColumn();

    // Real security_reports statistics for the user
    $reportsWhere = $userId !== null ? "WHERE user_id = :uid" : "";
    $repStatsSql = "
        SELECT
            COUNT(*) AS total_reports,
            SUM(CASE WHEN status IN ('Submitted', 'Under Review') THEN 1 ELSE 0 END) AS active_reports,
            SUM(CASE WHEN status = 'Confirmed' THEN 1 ELSE 0 END) AS confirmed_reports
        FROM security_reports
        $reportsWhere
    ";
    $repStatsStmt = $pdo->prepare($repStatsSql);
    $repStatsStmt->execute($params);
    $repStats = $repStatsStmt->fetch() ?: [
        'total_reports' => 0, 'active_reports' => 0, 'confirmed_reports' => 0
    ];

    $recentRepSql = "
        SELECT id, reported_url AS url, domain, report_type, description, status,
               DATE_FORMAT(created_at, '%b %d, %h:%i %p') AS formatted_time, created_at
        FROM security_reports
        $reportsWhere
        ORDER BY created_at DESC, id DESC
        LIMIT 3
    ";
    $recentRepStmt = $pdo->prepare($recentRepSql);
    $recentRepStmt->execute($params);
    $recentReports = $recentRepStmt->fetchAll();

    $recentScanCondition = $userId !== null ? "WHERE s.user_id = :uid" : "";
    $recentSql = "
        SELECT 
            s.id, s.original_url AS url, s.domain, s.scan_status AS status, s.prediction,
            s.risk_score, s.confidence, s.detection_method, s.is_https,
            s.explanation AS details, s.source, s.created_at,
            DATE_FORMAT(s.created_at, '%b %d, %h:%i %p') AS formatted_time,
            CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
        FROM scans s
        LEFT JOIN saved_links sl ON s.id = sl.scan_id " . ($userId !== null ? "AND sl.user_id = :uid_saved" : "") . "
        $recentScanCondition
        ORDER BY s.created_at DESC
        LIMIT 5
    ";
    $recentParams = $params;
    if ($userId !== null) {
        $recentParams[':uid_saved'] = $userId;
    }
    $recentStmt = $pdo->prepare($recentSql);
    $recentStmt->execute($recentParams);
    $recentScans = $recentStmt->fetchAll();

    $totalScans = (int)$stats['total_scans'];
    $httpsScans = (int)$stats['https_scans'];
    $httpsPct = $totalScans > 0 ? (int)round(($httpsScans / $totalScans) * 100) : 0;

    $hasSuspicious = (int)$stats['suspicious_scans'] > 0;
    $statusTitle = $hasSuspicious ? "Security Alert Detected" : "Device Fully Protected";
    $statusSubtitle = $hasSuspicious
        ? "{$stats['suspicious_scans']} suspicious link(s) found in recent scans."
        : "Linear SVM ONNX threat engine active.";

    ResponseHelper::json([
        'total_scans'          => $totalScans,
        'safe_scans'           => (int)$stats['safe_scans'],
        'suspicious_scans'     => (int)$stats['suspicious_scans'],
        'unverified_scans'     => (int)$stats['unverified_scans'],
        'today_scans'          => (int)$stats['today_scans'],
        'week_scans'           => (int)$stats['week_scans'],
        'https_percentage'     => $httpsPct,
        'saved_links_count'    => $savedCount,
        'reports_count'        => (int)$repStats['total_reports'],
        'active_reports_count' => (int)$repStats['active_reports'],
        'confirmed_reports_count' => (int)$repStats['confirmed_reports'],
        'has_suspicious'       => $hasSuspicious,
        'protection_title'     => $statusTitle,
        'protection_subtitle'  => $statusSubtitle,
        'user'                 => $currentUser ? [
            'id'    => (int)$currentUser['id'],
            'name'  => $currentUser['name'],
            'email' => $currentUser['email']
        ] : null,
        'recent_scans'         => array_map(function ($item) {
            return [
                'id'               => (string)$item['id'],
                'url'              => $item['url'],
                'domain'           => $item['domain'],
                'status'           => $item['status'],
                'prediction'       => $item['prediction'] ?? ($item['status'] === 'Suspicious' ? 'phishing' : ($item['status'] === 'Safe' ? 'legitimate' : 'unknown')),
                'risk_score'       => $item['risk_score'] !== null ? (float)$item['risk_score'] : null,
                'confidence'       => ($item['confidence'] !== null && (float)$item['confidence'] > 0) ? (float)$item['confidence'] : null,
                'detection_method' => $item['detection_method'],
                'timestamp'        => $item['formatted_time'] ?: $item['created_at'],
                'isSaved'          => (bool)$item['is_saved'],
                'details'          => $item['details'],
                'isHttps'          => (bool)$item['is_https'],
                'source'           => $item['source'] ?? 'Manual'
            ];
        }, $recentScans),
        'recent_reports'       => array_map(function ($r) {
            return [
                'id'             => (int)$r['id'],
                'url'            => $r['url'],
                'domain'         => $r['domain'] ?: $r['url'],
                'report_type'    => $r['report_type'],
                'description'    => $r['description'] ?? '',
                'status'         => $r['status'],
                'formatted_time' => $r['formatted_time'] ?: $r['created_at']
            ];
        }, $recentReports)
    ], "Dashboard metrics retrieved successfully");
}
