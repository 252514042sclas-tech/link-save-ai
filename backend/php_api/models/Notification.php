<?php
/**
 * Notification Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class Notification {
    public static function getByUser(?int $userId = null): array {
        $pdo = Database::getConnection();
        $where = $userId !== null ? "WHERE user_id = :uid OR user_id IS NULL" : "";
        $params = $userId !== null ? [':uid' => $userId] : [];

        $sql = "
            SELECT 
                id, user_id, title, message, type, is_unread, created_at,
                DATE_FORMAT(created_at, '%b %d, %h:%i %p') AS formatted_time
            FROM notifications 
            $where
            ORDER BY created_at DESC 
            LIMIT 50
        ";
        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);
        return $stmt->fetchAll();
    }

    public static function create(?int $userId, string $title, string $message, string $type = 'ALERT'): int {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            INSERT INTO notifications (user_id, title, message, type, is_unread)
            VALUES (:uid, :title, :msg, :type, 1)
        ");
        $stmt->execute([
            ':uid'   => $userId,
            ':title' => trim($title),
            ':msg'   => trim($message),
            ':type'  => $type
        ]);
        return (int)$pdo->lastInsertId();
    }

    public static function markAsRead(int $id, ?int $userId = null): bool {
        $pdo = Database::getConnection();
        $where = "WHERE id = :id";
        $params = [':id' => $id];
        if ($userId !== null) {
            $where .= " AND (user_id = :uid OR user_id IS NULL)";
            $params[':uid'] = $userId;
        }
        $stmt = $pdo->prepare("UPDATE notifications SET is_unread = 0 $where");
        return $stmt->execute($params);
    }

    public static function markAllAsRead(?int $userId = null): bool {
        $pdo = Database::getConnection();
        if ($userId !== null) {
            $stmt = $pdo->prepare("UPDATE notifications SET is_unread = 0 WHERE user_id = :uid OR user_id IS NULL");
            return $stmt->execute([':uid' => $userId]);
        }
        return (bool)$pdo->exec("UPDATE notifications SET is_unread = 0");
    }

    public static function clearAll(?int $userId = null): bool {
        $pdo = Database::getConnection();
        if ($userId !== null) {
            $stmt = $pdo->prepare("DELETE FROM notifications WHERE user_id = :uid");
            return $stmt->execute([':uid' => $userId]);
        }
        return (bool)$pdo->exec("DELETE FROM notifications");
    }
}
