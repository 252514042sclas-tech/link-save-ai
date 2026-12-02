<?php
/**
 * Learning Article Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class LearningArticle {
    public static function getAll(?string $category = null): array {
        $pdo = Database::getConnection();
        $where = "";
        $params = [];
        if (!empty($category)) {
            $where = "WHERE category = :category";
            $params[':category'] = trim($category);
        }

        $stmt = $pdo->prepare("
            SELECT 
                id, title, category, summary, content, created_at,
                DATE_FORMAT(created_at, '%b %d, %Y') AS formatted_date
            FROM learning_articles
            $where
            ORDER BY id ASC
        ");
        $stmt->execute($params);
        return $stmt->fetchAll();
    }

    public static function getById(int $id): ?array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("
            SELECT 
                id, title, category, summary, content, created_at,
                DATE_FORMAT(created_at, '%b %d, %Y') AS formatted_date
            FROM learning_articles
            WHERE id = :id
            LIMIT 1
        ");
        $stmt->execute([':id' => $id]);
        $article = $stmt->fetch();
        return $article ?: null;
    }

    public static function getCategories(): array {
        $pdo = Database::getConnection();
        $stmt = $pdo->query("SELECT DISTINCT category FROM learning_articles ORDER BY category ASC");
        return $stmt->fetchAll(PDO::FETCH_COLUMN);
    }
}

