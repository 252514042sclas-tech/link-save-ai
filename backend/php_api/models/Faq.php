<?php
/**
 * FAQ Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class Faq {
    public static function getAll(): array {
        $pdo = Database::getConnection();
        $stmt = $pdo->query("
            SELECT id, question, answer, order_num
            FROM faqs
            ORDER BY order_num ASC, id ASC
        ");
        return $stmt->fetchAll();
    }

    public static function getById(int $id): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT id, question, answer, order_num
            FROM faqs
            WHERE id = :id
            LIMIT 1
        ");
        $stmt->execute([':id' => $id]);
        $row = $stmt->fetch();
        return $row ?: null;
    }
}

