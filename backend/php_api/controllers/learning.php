<?php
/**
 * Learning Center Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../models/LearningArticle.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleLearning(string $method, ?int $id = null): void {
    if ($method !== 'GET') {
        ResponseHelper::methodNotAllowed("Method $method not allowed on /api/learning");
        return;
    }

    if ($id !== null) {
        $article = LearningArticle::getById($id);
        if (!$article) {
            ResponseHelper::notFound("Learning article #$id not found");
            return;
        }
        ResponseHelper::success($article, "Learning article retrieved");
    } else {
        $category = $_GET['category'] ?? null;
        $articles = LearningArticle::getAll($category);
        $categories = LearningArticle::getCategories();
        ResponseHelper::success([
            'total'      => count($articles),
            'categories' => $categories,
            'articles'   => $articles
        ], "Learning articles retrieved successfully");
    }
}

