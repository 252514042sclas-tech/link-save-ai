<?php
/**
 * FAQ Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../models/Faq.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleFaqs(string $method, ?int $id = null): void {
    if ($method !== 'GET') {
        ResponseHelper::methodNotAllowed("Method $method not allowed on /api/faqs");
        return;
    }

    if ($id !== null) {
        $faq = Faq::getById($id);
        if (!$faq) {
            ResponseHelper::notFound("FAQ #$id not found");
            return;
        }
        ResponseHelper::success($faq, "FAQ item retrieved");
    } else {
        $faqs = Faq::getAll();
        ResponseHelper::success([
            'total' => count($faqs),
            'faqs'  => $faqs
        ], "Frequently asked questions retrieved successfully");
    }
}

