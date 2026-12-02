<?php
/**
 * Scan Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class Scan {
    public static function create(array $data): array {
        $pdo = Database::getConnection();
        $prediction = $data['prediction'] ?? ($data['scan_status'] === 'Suspicious' ? 'phishing' : ($data['scan_status'] === 'Safe' ? 'legitimate' : 'unknown'));
        $stmt = $pdo->prepare("
            INSERT INTO scans 
                (user_id, original_url, normalized_url, domain, scan_status, prediction, risk_score, confidence, detection_method, is_https, explanation, source)
            VALUES 
                (:user_id, :original_url, :normalized_url, :domain, :scan_status, :prediction, :risk_score, :confidence, :detection_method, :is_https, :explanation, :source)
        ");
        $stmt->execute([
            ':user_id'          => $data['user_id'] ?? null,
            ':original_url'     => $data['original_url'],
            ':normalized_url'   => $data['normalized_url'],
            ':domain'           => $data['domain'],
            ':scan_status'      => $data['scan_status'],
            ':prediction'       => $prediction,
            ':risk_score'       => $data['risk_score'] ?? null,
            ':confidence'       => $data['confidence'] ?? 0.90,
            ':detection_method' => $data['detection_method'] ?? 'Decision Tree ML Classifier',
            ':is_https'         => !empty($data['is_https']) ? 1 : 0,
            ':explanation'      => $data['explanation'],
            ':source'           => $data['source'] ?? 'Manual'
        ]);

        $id = (int)$pdo->lastInsertId();
        return self::findById($id) ?: ['id' => $id];
    }

    public static function findById(int $id, ?int $userId = null): ?array {
        $pdo = Database::getConnection();
        $savedJoin = ($userId !== null) ? "AND sl.user_id = :uid_saved" : "";
        $params = [':id' => $id];
        if ($userId !== null) {
            $params[':uid_saved'] = $userId;
        }

        $stmt = $pdo->prepare("
            SELECT 
                s.id, s.user_id, s.original_url AS url, s.normalized_url, s.domain,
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
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function getList(?int $userId = null, ?string $filter = null, ?string $search = null, int $limit = 200): array {
        $pdo = Database::getConnection();
        $where = [];
        $params = [];

        if ($userId !== null) {
            $where[] = "s.user_id = :uid";
            $params[':uid'] = $userId;
        }

        if ($filter && $filter !== 'All') {
            $where[] = "s.scan_status = :status";
            $params[':status'] = $filter;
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
            LIMIT " . (int)$limit;

        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);
        return $stmt->fetchAll();
    }

    public static function delete(int $id, ?int $userId = null): bool {
        $pdo = Database::getConnection();
        if ($userId !== null) {
            $stmt = $pdo->prepare("DELETE FROM scans WHERE id = :id AND (user_id = :uid OR user_id IS NULL)");
            return $stmt->execute([':id' => $id, ':uid' => $userId]);
        }
        $stmt = $pdo->prepare("DELETE FROM scans WHERE id = :id");
        return $stmt->execute([':id' => $id]);
    }

    public static function clearAll(?int $userId = null): bool {
        $pdo = Database::getConnection();
        if ($userId !== null) {
            $stmt = $pdo->prepare("DELETE FROM scans WHERE user_id = :uid");
            return $stmt->execute([':uid' => $userId]);
        }
        return (bool)$pdo->exec("DELETE FROM scans");
    }
}

