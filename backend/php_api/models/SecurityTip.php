<?php
/**
 * Security Tip Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class SecurityTip {
    public static function getAll(): array {
        $pdo = Database::getConnection();
        $stmt = $pdo->query("
            SELECT 
                id, title, description, icon_name, overview, indicators, best_practices, created_at,
                DATE_FORMAT(created_at, '%b %d, %Y') AS formatted_date
            FROM security_tips
            ORDER BY id ASC
        ");
        return $stmt->fetchAll();
    }

    public static function getById(int $id): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT 
                id, title, description, icon_name, overview, indicators, best_practices, created_at,
                DATE_FORMAT(created_at, '%b %d, %Y') AS formatted_date
            FROM security_tips
            WHERE id = :id
            LIMIT 1
        ");
        $stmt->execute([':id' => $id]);
        $tip = $stmt->fetch();
        return $tip ?: null;
    }

    public static function create(string $title, string $description, string $iconName = 'Security', ?string $overview = null, ?string $indicators = null, ?string $bestPractices = null): int {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            INSERT INTO security_tips (title, description, icon_name, overview, indicators, best_practices)
            VALUES (:title, :description, :icon_name, :overview, :indicators, :best_practices)
        ");
        $stmt->execute([
            ':title'          => trim($title),
            ':description'    => trim($description),
            ':icon_name'      => trim($iconName),
            ':overview'       => $overview ? trim($overview) : null,
            ':indicators'     => $indicators ? trim($indicators) : null,
            ':best_practices' => $bestPractices ? trim($bestPractices) : null
        ]);
        return (int)$pdo->lastInsertId();
    }
}

