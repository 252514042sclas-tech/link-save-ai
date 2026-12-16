<?php
/**
 * Incoming Link Model (Notification-Captured URLs Pending / Scanned)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class IncomingLink {
    private static bool $tableEnsured = false;

    public static function ensureTable(PDO $pdo): void {
        if (self::$tableEnsured) {
            return;
        }
        $pdo->exec("
            CREATE TABLE IF NOT EXISTS incoming_links (
                id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                user_id INT NOT NULL,
                url VARCHAR(2048) NOT NULL,
                normalized_url VARCHAR(500) NOT NULL,
                domain VARCHAR(255) NOT NULL,
                source_app VARCHAR(100) NOT NULL DEFAULT 'Unknown App',
                package_name VARCHAR(150) DEFAULT NULL,
                scan_status ENUM('Pending', 'Safe', 'Suspicious', 'Malicious', 'Unable to Verify') NOT NULL DEFAULT 'Pending',
                scan_id INT DEFAULT NULL,
                prediction VARCHAR(50) DEFAULT NULL,
                risk_score DECIMAL(5,2) DEFAULT NULL,
                confidence DECIMAL(5,2) DEFAULT NULL,
                confidence_calibrated TINYINT(1) NOT NULL DEFAULT 0,
                detection_method VARCHAR(100) DEFAULT NULL,
                is_https TINYINT(1) NOT NULL DEFAULT 0,
                explanation TEXT DEFAULT NULL,
                features_json TEXT DEFAULT NULL,
                xai_reasons_json TEXT DEFAULT NULL,
                received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                scanned_at TIMESTAMP NULL DEFAULT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                KEY idx_incoming_user_status (user_id, scan_status),
                KEY idx_incoming_user_url (user_id, normalized_url(191)),
                KEY idx_incoming_received (received_at),
                CONSTRAINT fk_incoming_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
                CONSTRAINT fk_incoming_scan FOREIGN KEY (scan_id) REFERENCES scans (id) ON DELETE SET NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        ");
        self::$tableEnsured = true;
    }

    public static function getByUser(
        PDO $pdo,
        int $userId,
        string $status = 'All',
        string $search = '',
        int $limit = 150
    ): array {
        self::ensureTable($pdo);

        $where = ["il.user_id = :uid"];
        $params = [
            ':uid'       => $userId,
            ':uid_saved' => $userId
        ];

        $normalizedFilter = trim($status);
        if (in_array($normalizedFilter, ['Pending', 'Safe', 'Suspicious', 'Malicious', 'Unable to Verify'], true)) {
            $where[] = "il.scan_status = :status";
            $params[':status'] = $normalizedFilter;
        }

        if ($search !== '') {
            $where[] = "(il.url LIKE :search_url OR il.domain LIKE :search_domain OR il.source_app LIKE :search_app)";
            $params[':search_url'] = '%' . $search . '%';
            $params[':search_domain'] = '%' . $search . '%';
            $params[':search_app'] = '%' . $search . '%';
        }

        $safeLimit = max(1, min(300, $limit));
        $whereSql = implode(' AND ', $where);

        $sql = "
            SELECT
                il.*,
                DATE_FORMAT(il.received_at, '%b %d, %Y %h:%i %p') AS formatted_received_at,
                DATE_FORMAT(il.scanned_at, '%b %d, %Y %h:%i %p') AS formatted_scanned_at,
                CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
            FROM incoming_links il
            LEFT JOIN saved_links sl ON il.scan_id = sl.scan_id AND sl.user_id = :uid_saved
            WHERE $whereSql
            ORDER BY il.received_at DESC, il.id DESC
            LIMIT $safeLimit
        ";

        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);
        return $stmt->fetchAll();
    }

    public static function countPendingByUser(PDO $pdo, int $userId): int {
        self::ensureTable($pdo);
        $stmt = $pdo->prepare("SELECT COUNT(*) FROM incoming_links WHERE user_id = :uid AND scan_status = 'Pending'");
        $stmt->execute([':uid' => $userId]);
        return (int)$stmt->fetchColumn();
    }

    public static function findByIdForUser(PDO $pdo, int $id, int $userId): ?array {
        self::ensureTable($pdo);
        $stmt = $pdo->prepare("
            SELECT
                il.*,
                DATE_FORMAT(il.received_at, '%b %d, %Y %h:%i %p') AS formatted_received_at,
                DATE_FORMAT(il.scanned_at, '%b %d, %Y %h:%i %p') AS formatted_scanned_at,
                CASE WHEN sl.id IS NOT NULL THEN 1 ELSE 0 END AS is_saved
            FROM incoming_links il
            LEFT JOIN saved_links sl ON il.scan_id = sl.scan_id AND sl.user_id = :uid_saved
            WHERE il.id = :id AND il.user_id = :uid
            LIMIT 1
        ");
        $stmt->execute([
            ':id'        => $id,
            ':uid'       => $userId,
            ':uid_saved' => $userId
        ]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function createOrTouch(
        PDO $pdo,
        int $userId,
        string $url,
        string $normalizedUrl,
        string $domain,
        string $sourceApp,
        ?string $packageName,
        bool $isHttps
    ): array {
        self::ensureTable($pdo);

        $dupStmt = $pdo->prepare("
            SELECT id FROM incoming_links
            WHERE user_id = :uid AND normalized_url = :norm_url
            ORDER BY id DESC LIMIT 1
        ");
        $dupStmt->execute([
            ':uid'      => $userId,
            ':norm_url' => substr($normalizedUrl, 0, 500)
        ]);
        $existing = $dupStmt->fetch();

        if ($existing) {
            $id = (int)$existing['id'];
            $upd = $pdo->prepare("
                UPDATE incoming_links
                SET source_app = :source_app,
                    package_name = :package_name,
                    received_at = CURRENT_TIMESTAMP
                WHERE id = :id AND user_id = :uid
            ");
            $upd->execute([
                ':source_app'   => $sourceApp,
                ':package_name' => $packageName,
                ':id'           => $id,
                ':uid'          => $userId
            ]);
            return [
                'duplicate' => true,
                'item'      => self::findByIdForUser($pdo, $id, $userId)
            ];
        }

        $ins = $pdo->prepare("
            INSERT INTO incoming_links
                (user_id, url, normalized_url, domain, source_app, package_name, scan_status, is_https)
            VALUES
                (:uid, :url, :norm_url, :domain, :source_app, :package_name, 'Pending', :is_https)
        ");
        $ins->execute([
            ':uid'          => $userId,
            ':url'          => substr($url, 0, 2048),
            ':norm_url'     => substr($normalizedUrl, 0, 500),
            ':domain'       => substr($domain, 0, 255),
            ':source_app'   => substr($sourceApp, 0, 100),
            ':package_name' => $packageName ? substr($packageName, 0, 150) : null,
            ':is_https'     => $isHttps ? 1 : 0
        ]);

        $newId = (int)$pdo->lastInsertId();
        return [
            'duplicate' => false,
            'item'      => self::findByIdForUser($pdo, $newId, $userId)
        ];
    }

    public static function updateScanResult(PDO $pdo, int $id, int $userId, array $scanPayload): ?array {
        self::ensureTable($pdo);

        $featuresJson = !empty($scanPayload['features']) ? json_encode($scanPayload['features']) : null;
        $xaiJson = !empty($scanPayload['xai_reasons']) ? json_encode($scanPayload['xai_reasons']) : null;

        $stmt = $pdo->prepare("
            UPDATE incoming_links SET
                scan_status           = :scan_status,
                scan_id               = :scan_id,
                prediction            = :prediction,
                risk_score            = :risk_score,
                confidence            = :confidence,
                confidence_calibrated = :confidence_calibrated,
                detection_method      = :detection_method,
                is_https              = :is_https,
                explanation           = :explanation,
                features_json         = :features_json,
                xai_reasons_json      = :xai_reasons_json,
                scanned_at            = CURRENT_TIMESTAMP
            WHERE id = :id AND user_id = :uid
        ");

        $stmt->execute([
            ':scan_status'           => $scanPayload['status'] ?? 'Unable to Verify',
            ':scan_id'               => isset($scanPayload['id']) ? (int)$scanPayload['id'] : null,
            ':prediction'            => $scanPayload['prediction'] ?? 'unknown',
            ':risk_score'            => $scanPayload['risk_score'] ?? null,
            ':confidence'            => $scanPayload['confidence'] ?? null,
            ':confidence_calibrated' => !empty($scanPayload['confidence_calibrated']) ? 1 : 0,
            ':detection_method'      => substr((string)($scanPayload['detection_method'] ?? 'Linear SVM (ONNX)'), 0, 100),
            ':is_https'              => !empty($scanPayload['isHttps']) ? 1 : 0,
            ':explanation'           => $scanPayload['details'] ?? '',
            ':features_json'         => $featuresJson,
            ':xai_reasons_json'      => $xaiJson,
            ':id'                    => $id,
            ':uid'                   => $userId
        ]);

        return self::findByIdForUser($pdo, $id, $userId);
    }

    public static function deleteByIdForUser(PDO $pdo, int $id, int $userId): bool {
        self::ensureTable($pdo);
        $stmt = $pdo->prepare("DELETE FROM incoming_links WHERE id = :id AND user_id = :uid");
        $stmt->execute([':id' => $id, ':uid' => $userId]);
        return $stmt->rowCount() > 0;
    }

    public static function clearAllForUser(PDO $pdo, int $userId): int {
        self::ensureTable($pdo);
        $stmt = $pdo->prepare("DELETE FROM incoming_links WHERE user_id = :uid");
        $stmt->execute([':uid' => $userId]);
        return $stmt->rowCount();
    }
}
