<?php
/**
 * Notifications Controller
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../models/Notification.php';
require_once __DIR__ . '/../middleware/auth_middleware.php';
require_once __DIR__ . '/../services/response_helper.php';

function handleNotifications(string $method, ?int $id = null, ?string $subAction = null): void {
    $currentUser = AuthMiddleware::getCurrentUser();
    $userId = $currentUser ? (int)$currentUser['id'] : null;

    switch ($method) {
        case 'GET':
            $notifications = Notification::getByUser($userId);
            ResponseHelper::success([
                'total'         => count($notifications),
                'notifications' => $notifications
            ], "Notifications retrieved successfully");
            break;

        case 'PUT':
            if ($subAction === 'read' && $id !== null) {
                $ok = Notification::markAsRead($id, $userId);
                if ($ok) {
                    ResponseHelper::success(['id' => $id, 'is_unread' => 0], "Notification marked as read");
                } else {
                    ResponseHelper::serverError("Failed to update notification status");
                }
            } elseif ($subAction === 'read-all' || ($id === null && $subAction === null)) {
                Notification::markAllAsRead($userId);
                ResponseHelper::success(null, "All notifications marked as read");
            } else {
                ResponseHelper::badRequest("Invalid update action");
            }
            break;

        case 'DELETE':
            $ok = Notification::clearAll($userId);
            if ($ok) {
                ResponseHelper::success(null, "Notifications cleared successfully");
            } else {
                ResponseHelper::serverError("Failed to clear notifications");
            }
            break;

        default:
            ResponseHelper::methodNotAllowed("Method $method not allowed on /api/notifications");
    }
}

