<?php
/**
 * Scans Controller (URL Scanner & Message Scanner)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/url_analyzer.php';
require_once __DIR__ . '/../services/response_helper.php';

/**
 * Resolves user ID cleanly from Bearer token, X-User-Id header, or optional payload.
 */
function resolveScanUserId(PDO $pdo, array $input = []): ?int {
    $currentUser = AuthMiddleware::getCurrentUser();
    if ($currentUser) {
        return (int)$currentUser['id'];
    }
    $headerUserId = $_SERVER['HTTP_X_USER_ID'] ?? null;
    if ($headerUserId && is_numeric($headerUserId)) {
        return (int)$headerUserId;
    }
    if (!empty($input['user_id']) && is_numeric($input['user_id'])) {
        return (int)$input['user_id'];
    }
    $fallbackStmt = $pdo->query("SELECT id FROM users ORDER BY id DESC LIMIT 1");
    $fallback = $fallbackStmt ? $fallbackStmt->fetch() : null;
    return $fallback ? (int)$fallback['id'] : null;
}

/**
 * Formats a database scan row and attaches verified structural URL characteristics.
 */
function formatScanRecord(array $row, ?array $analysis = null): array {
    $url = $row['url'];
    $parsed = parse_url(preg_match('#^https?://#i', $url) ? $url : ('https://' . $url));
    $host = strtolower($parsed['host'] ?? ($row['domain'] ?? ''));
    $path = $parsed['path'] ?? '';
    $isHttps = (bool)$row['is_https'];

    $features = ($analysis && !empty($analysis['features']))
        ? $analysis['features']
        : UrlAnalyzer::extractFeatures($url, $host, $path, $isHttps);

    $riskIndicators = ($analysis && isset($analysis['risk_indicators']))
        ? $analysis['risk_indicators']
        : UrlAnalyzer::buildRiskIndicators($features);

    $detMethod = $row['detection_method'] ?? 'Linear SVM (ONNX)';
    $rawConf = isset($row['confidence']) && $row['confidence'] !== null ? (float)$row['confidence'] : null;
    $isCalibrated = $analysis !== null
        ? !empty($analysis['confidence_calibrated'])
        : ($rawConf !== null && $rawConf > 0.05 && stripos($detMethod, 'SVM') !== false && stripos($detMethod, 'Allowlist') === false);

    return [
        'id'                    => (string)$row['id'],
        'url'                   => $url,
        'domain'                => $row['domain'],
        'status'                => $row['status'],
        'prediction'            => $row['prediction'] ?? ($row['status'] === 'Suspicious' ? 'phishing' : ($row['status'] === 'Safe' ? 'legitimate' : 'unknown')),
        'risk_score'            => $row['risk_score'] !== null ? (float)$row['risk_score'] : null,
        'confidence'            => ($isCalibrated && $rawConf !== null) ? $rawConf : null,
        'confidence_calibrated' => $isCalibrated,
        'detection_method'      => $detMethod,
        'model_name'            => $analysis['model_name'] ?? 'Linear SVM (ONNX)',
        'isHttps'               => $isHttps,
        'timestamp'             => $row['formatted_time'] ?: $row['created_at'],
        'isSaved'               => !empty($row['is_saved']),
        'details'               => $row['details'],
        'source'                => $row['source'] ?? 'Manual',
        'features'              => $features,
        'risk_indicators'       => $riskIndicators
    ];
}

/**
 * Runs UrlAnalyzer::analyze(), persists the scan record to MySQL, and returns formatted payload.
 */
function executeAndPersistUrlScan(PDO $pdo, ?int $userId, string $rawUrl, string $source = 'Manual'): array {
    $analysis = UrlAnalyzer::analyze($rawUrl);

    $stmt = $pdo->prepare("
        INSERT INTO scans 
            (user_id, original_url, normalized_url, domain, scan_status, prediction, risk_score, confidence, detection_method, is_https, explanation, source)
        VALUES 
            (:user_id, :original_url, :normalized_url, :domain, :scan_status, :prediction, :risk_score, :confidence, :detection_method, :is_https, :explanation, :source)
    ");

    $stmt->execute([
        ':user_id'          => $userId,
        ':original_url'     => $rawUrl,
        ':normalized_url'   => $analysis['normalized_url'],
        ':domain'           => $analysis['domain'],
        ':scan_status'      => $analysis['status'],
        ':prediction'       => $analysis['prediction'] ?? ($analysis['status'] === 'Suspicious' ? 'phishing' : ($analysis['status'] === 'Safe' ? 'legitimate' : 'unknown')),
        ':risk_score'       => $analysis['risk_score'],
        ':confidence'       => $analysis['confidence'],
        ':detection_method' => substr($analysis['detection_method'], 0, 100),
        ':is_https'         => $analysis['is_https'] ? 1 : 0,
        ':explanation'      => $analysis['explanation'],
        ':source'           => substr($source, 0, 50)
    ]);

    $newId = (int)$pdo->lastInsertId();

    $fetchStmt = $pdo->prepare("
        SELECT 
            s.id, s.original_url AS url, s.domain, s.scan_status AS status, s.prediction,
            s.risk_score, s.confidence, s.detection_method, s.is_https,
            s.explanation AS details, s.source, s.created_at,
            DATE_FORMAT(s.created_at, '%b %d, %h:%i %p') AS formatted_time
        FROM scans s WHERE s.id = :id
    ");
    $fetchStmt->execute([':id' => $newId]);
    $row = $fetchStmt->fetch();

    return formatScanRecord($row, $analysis);
}

function handleScans(string $method, ?int $scanId = null): void {
    $pdo = Database::getConnection();
    $input = ($method === 'POST') ? ResponseHelper::getJsonInput() : [];
    $userId = resolveScanUserId($pdo, $input);

    // 1. Single scan operations: /api/scans/{id}
    if ($scanId !== null && $scanId > 0) {
        if ($method === 'GET') {
            $savedJoin = ($userId !== null) ? "AND sl.user_id = :uid_saved" : "";
            $params = [':id' => $scanId];
            if ($userId !== null) {
                $params[':uid_saved'] = $userId;
            }

            $stmt = $pdo->prepare("
                SELECT 
                    s.id, s.original_url AS url, s.normalized_url, s.domain,
                    s.scan_status AS status, s.prediction, s.risk_score, s.confidence,
                    s.detection_method, s.is_https, s.explanation AS details,
                    s.source, s.created_at,
                    DATE_FORMAT(s.created_at, '%b %d, %h:%i %p') AS formatted_time,
                    CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
                FROM scans s
                LEFT JOIN saved_links sl ON s.id = sl.scan_id $savedJoin
                WHERE s.id = :id
                LIMIT 1
            ");
            $stmt->execute($params);
            $scan = $stmt->fetch();

            if (!$scan) {
                ResponseHelper::notFound("Scan record #$scanId not found.");
            }

            ResponseHelper::json(formatScanRecord($scan), "Scan details retrieved");

        } elseif ($method === 'DELETE') {
            $checkStmt = $pdo->prepare("SELECT id, user_id FROM scans WHERE id = :id LIMIT 1");
            $checkStmt->execute([':id' => $scanId]);
            $scan = $checkStmt->fetch();

            if (!$scan) {
                ResponseHelper::notFound("Scan record not found.");
            }

            if ($userId !== null && $scan['user_id'] !== null && (int)$scan['user_id'] !== $userId) {
                ResponseHelper::forbidden("You do not have permission to delete this scan record.");
            }

            $delStmt = $pdo->prepare("DELETE FROM scans WHERE id = :id");
            $delStmt->execute([':id' => $scanId]);

            ResponseHelper::json(['id' => (string)$scanId], "Scan record deleted successfully");
        } else {
            ResponseHelper::error("Method not allowed", 405);
        }
        return;
    }

    // 2. Collection operations: /api/scans
    if ($method === 'POST') {
        $rawUrl = trim($input['url'] ?? '');
        $source = trim($input['source'] ?? 'Manual');

        if (empty($rawUrl)) {
            ResponseHelper::error("URL is required.", 400);
        }

        try {
            $formatted = executeAndPersistUrlScan($pdo, $userId, $rawUrl, $source);
            ResponseHelper::json($formatted, "Scan completed successfully", 201);
        } catch (Exception $e) {
            ResponseHelper::error("Scan processing error: " . $e->getMessage(), 500);
        }

    } elseif ($method === 'GET') {
        try {
            $filter = trim($_GET['filter'] ?? 'All');
            $search = trim($_GET['search'] ?? '');
            $limit = max(1, min(500, (int)($_GET['limit'] ?? 200)));

            $where = [];
            $params = [];

            if ($userId !== null) {
                $where[] = "s.user_id = :uid";
                $params[':uid'] = $userId;
            }

            if ($filter === 'Safe') {
                $where[] = "s.scan_status = 'Safe'";
            } elseif ($filter === 'Suspicious') {
                $where[] = "s.scan_status = 'Suspicious'";
            } elseif ($filter === 'Unable to Verify') {
                $where[] = "s.scan_status = 'Unable to Verify'";
            }

            if (!empty($search)) {
                $where[] = "(s.original_url LIKE :search OR s.domain LIKE :search)";
                $params[':search'] = "%$search%";
            }

            $whereClause = !empty($where) ? "WHERE " . implode(" AND ", $where) : "";

            $savedUserJoin = ($userId !== null) ? "AND sl.user_id = :uid_saved" : "";
            if ($userId !== null) {
                $params[':uid_saved'] = $userId;
            }

            $sql = "
                SELECT 
                    s.id, s.original_url AS url, s.domain, s.scan_status AS status, s.prediction,
                    s.risk_score, s.confidence, s.detection_method, s.is_https,
                    s.explanation AS details, s.source, s.created_at,
                    DATE_FORMAT(s.created_at, '%b %d, %h:%i %p') AS formatted_time,
                    CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
                FROM scans s
                LEFT JOIN saved_links sl ON s.id = sl.scan_id $savedUserJoin
                $whereClause
                ORDER BY s.created_at DESC
                LIMIT $limit
            ";

            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $scans = $stmt->fetchAll();

            $items = array_map(fn($item) => formatScanRecord($item), $scans);
            ResponseHelper::json($items, "Scan history retrieved");

        } catch (Exception $e) {
            ResponseHelper::error("Failed to retrieve scan history: " . $e->getMessage(), 500);
        }

    } elseif ($method === 'DELETE') {
        try {
            if ($userId !== null) {
                $delStmt = $pdo->prepare("DELETE FROM scans WHERE user_id = :uid");
                $delStmt->execute([':uid' => $userId]);
            } else {
                $pdo->exec("DELETE FROM scans");
            }
            ResponseHelper::json(null, "All scan history cleared successfully");
        } catch (Exception $e) {
            ResponseHelper::error("Failed to clear history: " . $e->getMessage(), 500);
        }
    } else {
        ResponseHelper::error("Method not allowed", 405);
    }
}

/**
 * POST /api/scans/message
 * Extracts HTTP/HTTPS URLs from SMS/WhatsApp message text, routes each URL through the
 * existing Linear SVM ONNX pipeline, and evaluates message-level scam wording separately.
 * Privacy guarantee: raw message text is NEVER persisted in the database.
 */
function handleMessageScan(): void {
    if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
        ResponseHelper::error("Method not allowed", 405);
    }

    $pdo = Database::getConnection();
    $input = ResponseHelper::getJsonInput();
    $message = trim($input['message'] ?? '');
    $saveUrlScans = !isset($input['save_url_scans']) || (bool)$input['save_url_scans'];

    if (empty($message)) {
        ResponseHelper::error("Message text is required for scanning.", 400);
    }
    if (strlen($message) > 5000) {
        ResponseHelper::error("Message text exceeds maximum allowed length (5000 characters).", 400);
    }

    $userId = resolveScanUserId($pdo, $input);

    try {
        $extractedUrls = UrlAnalyzer::extractHttpUrls($message, 10);
        $messageAnalysis = UrlAnalyzer::analyzeMessageText($message, count($extractedUrls));

        $urlResults = [];
        $hasSuspiciousUrl = false;
        $hasUnverifiedUrl = false;
        $hasSafeUrl = false;

        foreach ($extractedUrls as $url) {
            if ($saveUrlScans) {
                $scanResult = executeAndPersistUrlScan($pdo, $userId, $url, 'Message Scanner');
            } else {
                $analysis = UrlAnalyzer::analyze($url);
                $scanResult = formatScanRecord([
                    'id'               => (string)crc32($url),
                    'url'              => $url,
                    'domain'           => $analysis['domain'],
                    'status'           => $analysis['status'],
                    'prediction'       => $analysis['prediction'],
                    'risk_score'       => $analysis['risk_score'],
                    'confidence'       => $analysis['confidence'],
                    'detection_method' => $analysis['detection_method'],
                    'is_https'         => $analysis['is_https'],
                    'details'          => $analysis['explanation'],
                    'source'           => 'Message Scanner',
                    'created_at'       => date('Y-m-d H:i:s'),
                    'formatted_time'   => date('M d, h:i A'),
                    'is_saved'         => 0
                ], $analysis);
            }

            $urlResults[] = $scanResult;
            if (strcasecmp($scanResult['status'], 'Suspicious') === 0) {
                $hasSuspiciousUrl = true;
            } elseif (strcasecmp($scanResult['status'], 'Safe') === 0) {
                $hasSafeUrl = true;
            } else {
                $hasUnverifiedUrl = true;
            }
        }

        // Overall status respects tri-state honesty:
        // - Suspicious if any extracted URL was flagged by ML OR message has multi-signal High risk
        // - Unable to Verify if any URL couldn't be verified, or no URLs & Medium scam indicators
        // - Safe only if extracted URLs were verified Safe and message risk is Low (or no URLs & Low risk -> Unable to Verify if no link to verify)
        $msgRisk = $messageAnalysis['message_risk_level'];
        if ($hasSuspiciousUrl || $msgRisk === 'High') {
            $overallStatus = 'Suspicious';
        } elseif ($hasUnverifiedUrl || empty($extractedUrls) || $msgRisk === 'Medium') {
            $overallStatus = 'Unable to Verify';
        } else {
            $overallStatus = 'Safe';
        }

        $recommendations = [];
        if ($hasSuspiciousUrl) {
            $recommendations[] = "Do NOT tap or open the flagged link(s) inside this message.";
            $recommendations[] = "Never enter passwords, OTP codes, PINs, or payment details from this message.";
            $recommendations[] = "Block the sender and submit the suspicious URL via Report Suspicious Link.";
        } elseif ($msgRisk === 'High' || $msgRisk === 'Medium') {
            $recommendations[] = "The wording contains multiple scam/urgency indicators. Independently verify via the organization's official app or website.";
            $recommendations[] = "Do not share OTP codes or personal data with unsolicited senders.";
        } elseif (empty($extractedUrls)) {
            $recommendations[] = "No HTTP/HTTPS web links were found in this message. Stay alert for callback numbers or unsolicited requests.";
        } else {
            $recommendations[] = "Extracted link(s) passed Linear SVM (ONNX) verification. Still verify the sender identity before sharing sensitive details.";
        }

        ResponseHelper::json([
            'extracted_urls_count' => count($extractedUrls),
            'url_results'          => $urlResults,
            'message_risk_level'   => $msgRisk,
            'message_warnings'     => $messageAnalysis['message_warnings'],
            'overall_status'       => $overallStatus,
            'recommendations'      => $recommendations,
            'privacy_notice'       => 'Message text was inspected in memory only and was not stored in the database.'
        ], "Message scan completed successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Message scan error: " . $e->getMessage(), 500);
    }
}
