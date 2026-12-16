<?php
/**
 * Scans Controller (URL Scanner & Message Scanner)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';
require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../models/Notification.php';
require_once __DIR__ . '/../services/url_analyzer.php';
require_once __DIR__ . '/../services/response_helper.php';

/**
 * Requires an authenticated user via Bearer token and returns their user ID.
 */
function resolveScanUserId(): int {
    $currentUser = AuthMiddleware::requireAuth();
    return (int)$currentUser['id'];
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

    $xaiReasons = ($analysis && !empty($analysis['xai_reasons'])) ? $analysis['xai_reasons'] : $riskIndicators;
    if ($row['status'] === 'Safe') {
        $safeChecks = UrlAnalyzer::buildSafeVerificationChecks($features);
        $xaiReasons = array_values(array_unique(array_merge($xaiReasons, $safeChecks)));
    }

    $prediction = $row['prediction'] ?? (
        $row['status'] === 'Malicious' ? 'malicious' : (
            $row['status'] === 'Suspicious' ? 'phishing' : ($row['status'] === 'Safe' ? 'legitimate' : 'unknown')
        )
    );
    $isDemoDomain = $analysis !== null
        ? !empty($analysis['is_demonstration_domain'])
        : UrlAnalyzer::isDemonstrationDomain($host);

    $mlPredictionLabel = $analysis['ml_prediction_label'] ?? match ($prediction) {
        'legitimate' => 'Low Risk (Legitimate)',
        'phishing'   => 'Suspicious (Phishing)',
        'malicious'  => 'Malicious',
        default      => 'Inconclusive'
    };

    $verificationStatus = $analysis['verification_status'] ?? (
        $isDemoDomain ? 'Demonstration Domain / Not Verified' : (
            $row['status'] === 'Unable to Verify' ? 'Unable to Verify' : (
                ($row['status'] === 'Suspicious' || $row['status'] === 'Malicious') ? 'Flagged Suspicious' : (
                    $row['status'] === 'Safe' ? 'Verified Clean' : (
                        !empty($analysis['threat_intel_checked']) ? 'Verified Clean' : 'Unable to Verify'
                    )
                )
            )
        )
    );

    return [
        'id'                      => (string)$row['id'],
        'url'                     => $url,
        'normalized_url'          => $row['normalized_url'] ?? $url,
        'domain'                  => $row['domain'],
        'status'                  => $row['status'],
        'prediction'              => $prediction,
        'ml_prediction_label'     => $mlPredictionLabel,
        'verification_status'     => $verificationStatus,
        'is_demonstration_domain' => $isDemoDomain,
        'risk_score'              => $row['risk_score'] !== null ? (float)$row['risk_score'] : null,
        'confidence'              => ($isCalibrated && $rawConf !== null) ? $rawConf : null,
        'confidence_calibrated'   => $isCalibrated,
        'detection_method'        => $detMethod,
        'model_name'              => $analysis['model_name'] ?? 'Linear SVM (ONNX)',
        'isHttps'                 => $isHttps,
        'timestamp'               => $row['formatted_time'] ?: $row['created_at'],
        'isSaved'                 => !empty($row['is_saved']),
        'details'                 => $row['details'],
        'source'                  => $row['source'] ?? 'Manual',
        'features'                => $features,
        'risk_indicators'         => $riskIndicators,
        'xai_reasons'             => $xaiReasons
    ];
}

/**
 * Runs UrlAnalyzer::analyze(), deduplicates repeat identical user URLs, persists to MySQL, and returns formatted payload.
 */
function executeAndPersistUrlScan(PDO $pdo, int $userId, string $rawUrl, string $source = 'Manual'): array {
    $analysis = UrlAnalyzer::analyze($rawUrl);
    $prediction = $analysis['prediction'] ?? (
        $analysis['status'] === 'Malicious' ? 'malicious' : (
            $analysis['status'] === 'Suspicious' ? 'phishing' : ($analysis['status'] === 'Safe' ? 'legitimate' : 'unknown')
        )
    );
    $detMethod = substr($analysis['detection_method'], 0, 100);
    $cleanSource = substr($source, 0, 50);

    // Avoid duplicate scan records for the same user + normalized_url
    $dupStmt = $pdo->prepare("SELECT id FROM scans WHERE user_id = :user_id AND normalized_url = :normalized_url ORDER BY id DESC LIMIT 1");
    $dupStmt->execute([
        ':user_id'        => $userId,
        ':normalized_url' => $analysis['normalized_url']
    ]);
    $existing = $dupStmt->fetch();

    if ($existing) {
        $newId = (int)$existing['id'];
        $updStmt = $pdo->prepare("
            UPDATE scans SET
                original_url     = :original_url,
                domain           = :domain,
                scan_status      = :scan_status,
                prediction       = :prediction,
                risk_score       = :risk_score,
                confidence       = :confidence,
                detection_method = :detection_method,
                is_https         = :is_https,
                explanation      = :explanation,
                source           = :source,
                created_at       = CURRENT_TIMESTAMP
            WHERE id = :id
        ");
        $updStmt->execute([
            ':original_url'     => $rawUrl,
            ':domain'           => $analysis['domain'],
            ':scan_status'      => $analysis['status'],
            ':prediction'       => $prediction,
            ':risk_score'       => $analysis['risk_score'],
            ':confidence'       => $analysis['confidence'],
            ':detection_method' => $detMethod,
            ':is_https'         => $analysis['is_https'] ? 1 : 0,
            ':explanation'      => $analysis['explanation'],
            ':source'           => $cleanSource,
            ':id'               => $newId
        ]);
    } else {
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
            ':prediction'       => $prediction,
            ':risk_score'       => $analysis['risk_score'],
            ':confidence'       => $analysis['confidence'],
            ':detection_method' => $detMethod,
            ':is_https'         => $analysis['is_https'] ? 1 : 0,
            ':explanation'      => $analysis['explanation'],
            ':source'           => $cleanSource
        ]);

        $newId = (int)$pdo->lastInsertId();

        // Persist a security notification in MySQL when a new scan detects a threat
        if (in_array($analysis['status'], ['Suspicious', 'Malicious'], true)) {
            $notifTitle = $analysis['status'] === 'Malicious'
                ? 'Malicious Link Detected'
                : 'Suspicious Link Detected';
            $notifMsg = sprintf(
                '%s scan (%s): %s',
                $cleanSource ?: 'Scanner',
                $analysis['status'],
                $rawUrl
            );
            Notification::create($userId, $notifTitle, $notifMsg, 'ALERT');
        }
    }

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
    $userId = resolveScanUserId();
    $input = ($method === 'POST') ? ResponseHelper::getJsonInput() : [];

    // 1. Single scan operations: /api/scans/{id}
    if ($scanId !== null && $scanId > 0) {
        if ($method === 'GET') {
            $savedJoin = "AND sl.user_id = :uid_saved";
            $params = [
                ':id'        => $scanId,
                ':uid'       => $userId,
                ':uid_saved' => $userId
            ];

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
                WHERE s.id = :id AND s.user_id = :uid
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

            if ($scan['user_id'] === null || (int)$scan['user_id'] !== $userId) {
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

            $where = ["s.user_id = :uid"];
            $params = [':uid' => $userId];

            if ($filter === 'Safe') {
                $where[] = "s.scan_status = 'Safe'";
            } elseif ($filter === 'Suspicious') {
                $where[] = "s.scan_status = 'Suspicious'";
            } elseif ($filter === 'Malicious') {
                $where[] = "s.scan_status = 'Malicious'";
            } elseif ($filter === 'Unable to Verify') {
                $where[] = "s.scan_status = 'Unable to Verify'";
            }

            if (!empty($search)) {
                $where[] = "(s.original_url LIKE :search_url OR s.domain LIKE :search_domain)";
                $params[':search_url'] = "%$search%";
                $params[':search_domain'] = "%$search%";
            }

            $whereClause = !empty($where) ? "WHERE " . implode(" AND ", $where) : "";

            $savedUserJoin = "AND sl.user_id = :uid_saved";
            $params[':uid_saved'] = $userId;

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
            error_log("Scan history retrieval error: " . $e->getMessage());
            ResponseHelper::error("Failed to retrieve scan history.", 500);
        }

    } elseif ($method === 'DELETE') {
        try {
            $delStmt = $pdo->prepare("DELETE FROM scans WHERE user_id = :uid");
            $delStmt->execute([':uid' => $userId]);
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

    $userId = resolveScanUserId();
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

    try {
        $extractedUrls = UrlAnalyzer::extractMessageCandidateUrls($message, 10);
        $messageAnalysis = UrlAnalyzer::analyzeMessageText($message, count($extractedUrls));

        $urlResults = [];
        $hasSuspiciousUrl = false;
        $hasUnverifiedUrl = false;
        $hasDemoUrl = false;
        $hasLowRiskMlUrl = false;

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
            $uStatus = (string)($scanResult['status'] ?? '');
            $uVerif = (string)($scanResult['verification_status'] ?? '');
            $uPred = (string)($scanResult['prediction'] ?? '');

            if (!empty($scanResult['is_demonstration_domain']) || stripos($uVerif, 'Demonstration Domain') !== false) {
                $hasDemoUrl = true;
            }
            if ($uPred === 'legitimate') {
                $hasLowRiskMlUrl = true;
            }

            if (strcasecmp($uStatus, 'Suspicious') === 0 || strcasecmp($uStatus, 'Malicious') === 0) {
                $hasSuspiciousUrl = true;
            } elseif (
                strcasecmp($uStatus, 'Unable to Verify') === 0 ||
                stripos($uVerif, 'Unable to Verify') !== false ||
                stripos($uVerif, 'Not Verified') !== false
            ) {
                $hasUnverifiedUrl = true;
            }
        }

        // Task 2 Combined Risk Rules:
        // 1. If message risk is HIGH -> Suspicious (even if URL ML model predicts Low Risk / Safe).
        // 2. If URL risk is HIGH (Suspicious/Malicious) -> Suspicious (even if message wording is normal).
        // 3. If both are LOW and analysis completed without unverified/demo URLs -> Low Risk.
        // 4. If URL verification is incomplete / demonstration domain / Medium message risk -> Unable to Verify.
        $msgRisk = $messageAnalysis['message_risk_level'];
        if ($msgRisk === 'High' || $hasSuspiciousUrl) {
            $overallStatus = 'Suspicious';
        } elseif ($hasUnverifiedUrl || $hasDemoUrl || $msgRisk === 'Medium') {
            $overallStatus = 'Unable to Verify';
        } else {
            $overallStatus = 'Low Risk';
        }

        $warningTitles = array_map(
            fn($w) => strtolower(str_replace([' & ', ' / '], [' and ', ' / '], $w['category'])),
            $messageAnalysis['message_warnings']
        );
        $warningSummaryText = !empty($warningTitles) ? implode(', ', $warningTitles) : '';

        if ($msgRisk === 'High' && $hasSuspiciousUrl) {
            $assessmentReason = "Your message contains suspicious wording ({$warningSummaryText}) and an extracted URL was also flagged as Suspicious by security analysis.";
        } elseif ($msgRisk === 'High' && $hasDemoUrl) {
            $assessmentReason = "Your message contains suspicious wording ({$warningSummaryText}). Although the URL model returned a low-risk prediction for a reserved demonstration domain that is not verified safe, the overall message is classified as Suspicious.";
        } elseif ($msgRisk === 'High' && $hasLowRiskMlUrl) {
            $assessmentReason = "Your message contains suspicious wording ({$warningSummaryText}). Although the URL model returned a low-risk lexical prediction, high-risk message wording takes precedence and the overall message is classified as Suspicious.";
        } elseif ($msgRisk === 'High') {
            $assessmentReason = "Your message contains high-risk suspicious wording ({$warningSummaryText}) even without an embedded link, so the overall assessment is Suspicious.";
        } elseif ($hasSuspiciousUrl) {
            $assessmentReason = "Although the message wording appears normal, URL security analysis and the Linear SVM (ONNX) model flagged an extracted link as Suspicious, so the overall message is Suspicious.";
        } elseif ($hasDemoUrl) {
            $assessmentReason = "No suspicious wording indicators were detected in your message. However, the extracted URL uses a reserved demonstration domain (Demonstration Domain / Not Verified) and cannot be confirmed safe, so the overall assessment is Unable to Verify.";
        } elseif ($hasUnverifiedUrl) {
            $assessmentReason = "No suspicious wording indicators were detected, but external threat intelligence could not verify an extracted URL, so the overall assessment is Unable to Verify.";
        } elseif ($msgRisk === 'Medium') {
            $assessmentReason = "Moderate wording warning signals were detected ({$warningSummaryText}). Safety could not be fully verified.";
        } elseif (empty($extractedUrls)) {
            $assessmentReason = "No suspicious wording indicators and no URLs were detected in this message. Overall security assessment is Low Risk.";
        } else {
            $assessmentReason = "No suspicious wording indicators were detected and all extracted URL(s) passed verification checks. Overall assessment is Low Risk.";
        }

        $recommendations = [];
        if ($hasSuspiciousUrl) {
            $recommendations[] = "Do NOT tap or open the flagged link(s) inside this message.";
            $recommendations[] = "Never enter passwords, OTP codes, PINs, or payment details from this message.";
            $recommendations[] = "Block the sender and submit the suspicious URL via Report Suspicious Link.";
        } elseif ($msgRisk === 'High') {
            $recommendations[] = "Treat this message as Suspicious due to high-risk scam wording, regardless of any link prediction.";
            $recommendations[] = "Never share OTP codes, PINs, passwords, or payment details. Verify independently via the organization's official app or website.";
        } elseif ($hasDemoUrl || $hasUnverifiedUrl) {
            $recommendations[] = "An ML prediction alone does not verify a URL as safe. Only open unverified or demonstration links if you directly recognize the trusted destination.";
            $recommendations[] = "Still verify domain spelling before signing in or sharing sensitive details.";
        } elseif ($msgRisk === 'Medium') {
            $recommendations[] = "Caution wording was detected in this message. Independently verify the sender before taking any action.";
        } elseif (empty($extractedUrls)) {
            $recommendations[] = "No URLs or suspicious scam phrases were detected. Stay vigilant against unexpected personal or payment requests.";
        } else {
            $recommendations[] = "Extracted link(s) and message wording showed low risk. Always double-check sender identity before entering credentials.";
        }

        ResponseHelper::json([
            'extracted_urls_count' => count($extractedUrls),
            'url_results'          => $urlResults,
            'message_risk_level'   => $msgRisk,
            'message_warnings'     => $messageAnalysis['message_warnings'],
            'overall_status'       => $overallStatus,
            'assessment_reason'    => $assessmentReason,
            'recommendations'      => $recommendations,
            'privacy_notice'       => 'Message text was inspected in memory only and was not stored in the database.'
        ], "Message scan completed successfully");

    } catch (Exception $e) {
        ResponseHelper::error("Message scan error: " . $e->getMessage(), 500);
    }
}
