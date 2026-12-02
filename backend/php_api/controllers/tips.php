<?php
/**
 * Security Tips Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../models/SecurityTip.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleTips(string $method, ?int $id = null): void {
    if ($method !== 'GET') {
        ResponseHelper::methodNotAllowed("Method $method not allowed on /api/tips");
        return;
    }

    if ($id !== null) {
        $tip = SecurityTip::getById($id);
        if (!$tip) {
            ResponseHelper::notFound("Security tip #$id not found");
            return;
        }
        ResponseHelper::success($tip, "Security tip details retrieved");
    } else {
        $tips = SecurityTip::getAll();
        ResponseHelper::success([
            'total' => count($tips),
            'tips'  => $tips
        ], "Security tips retrieved successfully");
    }
}

