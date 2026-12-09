<?php
/**
 * Notification Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class Notification {
    public static function getByUser(int $userId): array {
        $pdo = Database::getConnection();
        $sql = "
            SELECT 
                id, user_id, title, message, type, is_unread, created_at,
                DATE_FORMAT(created_at, '%b %d, %h:%i %p') AS formatted_time
            FROM notifications 
            WHERE user_id = :uid
            ORDER BY created_at DESC 
            LIMIT 50
        ";
        $stmt = $pdo->prepare($sql);
        $stmt->execute([':uid' => $userId]);
        return $stmt->fetchAll();
    }

    public static function create(int $userId, string $title, string $message, string $type = 'ALERT'): int {
        $pdo = Database::getConnection();
        $cleanTitle = trim($title);
        $cleanMsg = trim($message);

        // Deduplicate identical unread alerts so repeated scans do not create duplicate notifications
        $dup = $pdo->prepare("
            SELECT id FROM notifications
            WHERE user_id = :uid AND title = :title AND message = :msg AND is_unread = 1
            ORDER BY id DESC LIMIT 1
        ");
        $dup->execute([
            ':uid'   => $userId,
            ':title' => $cleanTitle,
            ':msg'   => $cleanMsg
        ]);
        $existing = $dup->fetch();
        if ($existing) {
            $eid = (int)$existing['id'];
            $pdo->prepare("UPDATE notifications SET created_at = CURRENT_TIMESTAMP WHERE id = :id")
                ->execute([':id' => $eid]);
            return $eid;
        }

        $stmt = $pdo->prepare("
            INSERT INTO notifications (user_id, title, message, type, is_unread)
            VALUES (:uid, :title, :msg, :type, 1)
        ");
        $stmt->execute([
            ':uid'   => $userId,
            ':title' => $cleanTitle,
            ':msg'   => $cleanMsg,
            ':type'  => $type
        ]);
        return (int)$pdo->lastInsertId();
    }

    public static function markAsRead(int $id, int $userId): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("UPDATE notifications SET is_unread = 0 WHERE id = :id AND user_id = :uid");
        return $stmt->execute([':id' => $id, ':uid' => $userId]);
    }

    public static function markAllAsRead(int $userId): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("UPDATE notifications SET is_unread = 0 WHERE user_id = :uid");
        return $stmt->execute([':uid' => $userId]);
    }

    public static function clearAll(int $userId): bool {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("DELETE FROM notifications WHERE user_id = :uid");
        return $stmt->execute([':uid' => $userId]);
    }
}
