<?php
/**
 * Cross-Origin Resource Sharing (CORS) Configuration
 * LinkSafe AI Backend
 */

function handleCors(): void {
    // Allow from any origin during development (e.g. Android Emulator, physical device, web)
    header("Access-Control-Allow-Origin: *");
    header("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS");
    header("Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With, Origin, Accept");
    header("Access-Control-Max-Age: 86400"); // Cache preflight for 24 hours

    // Handle preflight OPTIONS request
    if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
        http_response_code(200);
        exit(0);
    }
}

