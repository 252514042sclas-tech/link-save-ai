<?php
/**
 * Standardized JSON Response Helper
 * LinkSafe AI Backend
 */

class ResponseHelper {
    public static function json(mixed $data = null, string $message = "", int $statusCode = 200, bool $success = true): void {
        http_response_code($statusCode);
        header('Content-Type: application/json; charset=UTF-8');
        echo json_encode([
            'success'   => $success,
            'message'   => $message,
            'data'      => $data,
            'error'     => $success ? null : $message,
            'timestamp' => date('c')
        ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        exit(0);
    }

    public static function success(mixed $data = null, string $message = "Success"): void {
        self::json($data, $message, 200, true);
    }

    public static function error(string $message, int $statusCode = 400, mixed $data = null): void {
        self::json($data, $message, $statusCode, false);
    }

    public static function notFound(string $message = "Resource not found"): void {
        self::error($message, 404);
    }

    public static function unauthorized(string $message = "Unauthorized: Invalid or missing token"): void {
        self::error($message, 401);
    }

    public static function forbidden(string $message = "Forbidden: Access denied"): void {
        self::error($message, 403);
    }

    public static function methodNotAllowed(string $message = "Method not allowed"): void {
        self::error($message, 405);
    }

    public static function badRequest(string $message = "Bad request"): void {
        self::error($message, 400);
    }

    public static function serverError(string $message = "Internal server error"): void {
        self::error($message, 500);
    }

    public static function getJsonInput(): array {
        $raw = file_get_contents('php://input');
        if (empty($raw)) {
            return $_POST ?: [];
        }
        $data = json_decode($raw, true);
        return is_array($data) ? $data : [];
    }
}
