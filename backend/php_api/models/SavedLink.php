<?php
/**
 * SavedLink Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class SavedLink {
    public static function getByUser(int $userId): array {
        $pdo = Database::getConnection();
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
        return $stmt->fetchAll();
    }

    public static function toggle(int $userId, int $scanId, ?string $title = null, string $category = 'General'): bool {
        $pdo = Database::getConnection();

        // Check if exists
        $check = $pdo->prepare("SELECT id FROM saved_links WHERE user_id = :uid AND scan_id = :sid LIMIT 1");
        $check->execute([':uid' => $userId, ':sid' => $scanId]);
        $existing = $check->fetch();

        if ($existing) {
            $del = $pdo->prepare("DELETE FROM saved_links WHERE id = :id");
            $del->execute([':id' => $existing['id']]);
            return false; // Removed
        }

        // Fetch domain for fallback title
        $scanStmt = $pdo->prepare("SELECT domain FROM scans WHERE id = :id LIMIT 1");
        $scanStmt->execute([':id' => $scanId]);
        $domain = $scanStmt->fetchColumn() ?: 'Link';

        $ins = $pdo->prepare("INSERT INTO saved_links (user_id, scan_id, custom_title, category) VALUES (:uid, :sid, :title, :cat)");
        $ins->execute([
            ':uid'   => $userId,
            ':sid'   => $scanId,
            ':title' => $title ?: $domain,
            ':cat'   => $category ?: 'General'
        ]);
        return true; // Saved
    }

    public static function delete(int $userId, int $idOrScanId): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("DELETE FROM saved_links WHERE user_id = :uid AND (id = :id OR scan_id = :sid)");
        return $stmt->execute([':uid' => $userId, ':id' => $idOrScanId, ':sid' => $idOrScanId]);
    }
}

