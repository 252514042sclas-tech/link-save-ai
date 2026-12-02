<?php
/**
 * SecurityReport Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class SecurityReport {
    public const ALLOWED_TYPES = [
        'Phishing',
        'Malware',
        'Scam / Fraud',
        'Lookalike Domain',
        'Suspicious SMS',
        'Impersonation',
        'Other'
    ];

    public static function normalizeAndValidateUrl(string $rawUrl): ?array {
        $trimmed = trim($rawUrl);
        if ($trimmed === '' || strlen($trimmed) > 950 || str_contains($trimmed, ' ')) {
            return null;
        }
        $normalized = preg_match('#^https?://#i', $trimmed) ? $trimmed : ('https://' . $trimmed);
        $parsed = parse_url($normalized);
        if ($parsed === false || empty($parsed['host']) || !str_contains($parsed['host'], '.')) {
            return null;
        }
        $scheme = strtolower($parsed['scheme'] ?? '');
        if ($scheme !== 'http' && $scheme !== 'https') {
            return null;
        }
        $host = strtolower($parsed['host']);
        if ($host === 'localhost' || $host === '127.0.0.1' || $host === '::1') {
            return null;
        }
        if (filter_var($host, FILTER_VALIDATE_IP) &&
            !filter_var($host, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE)) {
            return null;
        }

        return [
            'original'   => $trimmed,
            'normalized' => substr($normalized, 0, 500),
            'domain'     => substr($host, 0, 255)
        ];
    }

    public static function hasActiveDuplicate(int $userId, string $normalizedUrl): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT id, status, DATE_FORMAT(created_at, '%b %d, %Y • %h:%i %p') AS formatted_time
            FROM security_reports
            WHERE user_id = :uid
              AND normalized_url = :nurl
              AND status IN ('Submitted', 'Under Review')
            ORDER BY id DESC
            LIMIT 1
        ");
        $stmt->execute([
            ':uid'  => $userId,
            ':nurl' => $normalizedUrl
        ]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function countRecentReportsByUser(int $userId): int {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT COUNT(*) FROM security_reports
            WHERE user_id = :uid AND created_at >= (NOW() - INTERVAL 1 HOUR)
        ");
        $stmt->execute([':uid' => $userId]);
        return (int)$stmt->fetchColumn();
    }

    /**
     * Creates a new user-submitted report.
     * Security rule: User submissions ALWAYS start with status 'Submitted' and NEVER 'Confirmed'.
     */
    public static function create(
        int $userId,
        string $rawUrl,
        string $normalizedUrl,
        string $domain,
        string $type,
        string $description,
        ?int $scanId = null
    ): array {
        $pdo = Database::getConnection();
        $safeType = in_array($type, self::ALLOWED_TYPES, true) ? $type : 'Phishing';
        $safeDesc = substr(trim($description), 0, 1000);

        $stmt = $pdo->prepare("
            INSERT INTO security_reports
                (user_id, scan_id, reported_url, normalized_url, domain, report_type, description, status)
            VALUES
                (:uid, :scan_id, :url, :nurl, :domain, :type, :desc, 'Submitted')
        ");
        $stmt->execute([
            ':uid'     => $userId,
            ':scan_id' => $scanId,
            ':url'     => substr(trim($rawUrl), 0, 1000),
            ':nurl'    => $normalizedUrl,
            ':domain'  => $domain,
            ':type'    => $safeType,
            ':desc'    => $safeDesc
        ]);

        $id = (int)$pdo->lastInsertId();
        return self::findById($id) ?? [
            'id'             => $id,
            'url'            => trim($rawUrl),
            'domain'         => $domain,
            'report_type'    => $safeType,
            'description'    => $safeDesc,
            'status'         => 'Submitted',
            'formatted_time' => date('M d, Y • h:i A')
        ];
    }

    public static function findById(int $id): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT id, user_id, scan_id, reported_url AS url, normalized_url, domain,
                   report_type, description, status, created_at, updated_at,
                   DATE_FORMAT(created_at, '%b %d, %Y • %h:%i %p') AS formatted_time
            FROM security_reports
            WHERE id = :id
            LIMIT 1
        ");
        $stmt->execute([':id' => $id]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function getByUser(int $userId, int $limit = 100): array {
        $pdo = Database::getConnection();
        $limit = max(1, min(200, $limit));
        $stmt = $pdo->prepare("
            SELECT id, user_id, scan_id, reported_url AS url, normalized_url, domain,
                   report_type, description, status, created_at, updated_at,
                   DATE_FORMAT(created_at, '%b %d, %Y • %h:%i %p') AS formatted_time
            FROM security_reports
            WHERE user_id = :uid
            ORDER BY created_at DESC, id DESC
            LIMIT $limit
        ");
        $stmt->execute([':uid' => $userId]);
        $rows = $stmt->fetchAll();

        return array_map(function ($r) {
            return [
                'id'             => (int)$r['id'],
                'scan_id'        => $r['scan_id'] !== null ? (int)$r['scan_id'] : null,
                'url'            => $r['url'],
                'domain'         => $r['domain'] ?: parse_url($r['url'], PHP_URL_HOST) ?: $r['url'],
                'report_type'    => $r['report_type'],
                'description'    => $r['description'] ?? '',
                'status'         => $r['status'],
                'formatted_time' => $r['formatted_time'] ?: $r['created_at'],
                'created_at'     => $r['created_at']
            ];
        }, $rows);
    }
}
