<?php
/**
 * Reports Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/cors.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../models/SecurityReport.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleReports(string $method): void {
    $currentUser = AuthMiddleware::requireAuth();
    $userId = (int)$currentUser['id'];

    if ($method === 'GET') {
        try {
            $reports = SecurityReport::getByUser($userId);
            ResponseHelper::json([
                'total'   => count($reports),
                'reports' => $reports
            ], "User security reports retrieved successfully");
        } catch (Exception $e) {
            ResponseHelper::error("Failed to retrieve reports: " . $e->getMessage(), 500);
        }
        return;
    }

    if ($method === 'POST') {
        $input = ResponseHelper::getJsonInput();
        $rawUrl = trim($input['url'] ?? '');
        $reportType = trim($input['report_type'] ?? 'Phishing');
        $description = trim($input['description'] ?? '');
        $scanId = isset($input['scan_id']) && is_numeric($input['scan_id']) ? (int)$input['scan_id'] : null;

        if (empty($rawUrl)) {
            ResponseHelper::error("Reported URL is required.", 400);
        }

        $validated = SecurityReport::normalizeAndValidateUrl($rawUrl);
        if ($validated === null) {
            ResponseHelper::error("Please provide a valid HTTP/HTTPS web URL with a public domain.", 400);
        }

        try {
            // Prevent duplicate report abuse for active reports by the same user
            $existing = SecurityReport::hasActiveDuplicate($userId, $validated['normalized']);
            if ($existing !== null) {
                ResponseHelper::error(
                    "You have already reported this URL (Status: {$existing['status']}).",
                    409
                );
            }

            // Hourly abuse rate limit
            if (SecurityReport::countRecentReportsByUser($userId) >= 15) {
                ResponseHelper::error("Report rate limit reached. Please try again later.", 429);
            }

            $report = SecurityReport::create(
                $userId,
                $validated['original'],
                $validated['normalized'],
                $validated['domain'],
                $reportType,
                $description,
                $scanId
            );

            ResponseHelper::json([
                'report_id'      => (int)$report['id'],
                'url'            => $report['url'],
                'domain'         => $report['domain'],
                'report_type'    => $report['report_type'],
                'description'    => $report['description'] ?? '',
                'status'         => 'Submitted',
                'formatted_time' => $report['formatted_time']
            ], "Report submitted for verification (Status: Submitted).", 201);

        } catch (Exception $e) {
            ResponseHelper::error("Failed to submit report: " . $e->getMessage(), 500);
        }
        return;
    }

    ResponseHelper::error("Method not allowed", 405);
}
