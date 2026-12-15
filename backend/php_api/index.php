<?php
/**
 * LinkSafe AI — REST API Front Controller & Central Router
 */

require_once __DIR__ . '/config/cors.php';
require_once __DIR__ . '/services/response_helper.php';

handleCors();

$method = $_SERVER['REQUEST_METHOD'];
$uri = $_SERVER['REQUEST_URI'] ?? '/';
$path = parse_url($uri, PHP_URL_PATH);

// Strip base directory and index.php
$baseDir = '/linksafe_api';
if (str_starts_with($path, $baseDir)) {
    $path = substr($path, strlen($baseDir));
}
if (str_starts_with($path, '/index.php')) {
    $path = substr($path, strlen('/index.php'));
}
$path = '/' . trim($path, '/');

// Query parameter fallback (?endpoint=... or ?route=...)
if ($path === '/' && isset($_GET['route'])) {
    $path = '/' . trim($_GET['route'], '/');
} elseif ($path === '/' && isset($_GET['endpoint'])) {
    $path = '/api/' . trim($_GET['endpoint'], '/');
}

// 1. Root / Service Health Check
if ($path === '/' || $path === '') {
    ResponseHelper::json([
        'service'   => 'LinkSafe AI REST API',
        'version'   => '1.0.0',
        'status'    => 'running',
        'database'  => 'MySQL (linksafe_ai)',
        'endpoints' => [
            'POST /api/auth/register',
            'POST /api/auth/login',
            'POST /api/auth/logout',
            'GET  /api/auth/me',
            'POST /api/auth/forgot-password',
            'POST /api/auth/verify-otp',
            'POST /api/auth/reset-password',
            'GET  /api/dashboard',
            'POST /api/scans',
            'POST /api/scans/message',
            'GET  /api/scans',
            'GET  /api/history',
            'GET  /api/scans/{id}',
            'DELETE /api/scans/{id}',
            'DELETE /api/scans',
            'GET  /api/saved',
            'POST /api/saved',
            'DELETE /api/saved/{id}',
            'GET  /api/profile',
            'PUT  /api/profile',
            'GET  /api/settings',
            'PUT  /api/settings',
            'POST /api/reports',
            'GET  /api/reports',
            'GET  /api/notifications',
            'PUT  /api/notifications/{id}/read',
            'PUT  /api/notifications/read-all',
            'DELETE /api/notifications',
            'GET  /api/tips',
            'GET  /api/tips/{id}',
            'GET  /api/learning',
            'GET  /api/learning/{id}',
            'GET  /api/faqs',
            'GET  /api/intel/status',
            'GET  /api/incoming-links',
            'POST /api/incoming-links',
            'POST /api/incoming-links/{id}/scan',
            'POST /api/incoming-links/{id}/save',
            'DELETE /api/incoming-links/{id}'
        ]
    ], "LinkSafe AI API Gateway Online");
}

// 2. Auth Routes
if ($path === '/api/auth/register') {
    require __DIR__ . '/api/auth/register.php';
    exit;
}
if ($path === '/api/auth/login') {
    require __DIR__ . '/api/auth/login.php';
    exit;
}
if ($path === '/api/auth/logout') {
    require __DIR__ . '/api/auth/logout.php';
    exit;
}
if ($path === '/api/auth/me') {
    require __DIR__ . '/api/auth/me.php';
    exit;
}
if ($path === '/api/auth/forgot-password') {
    require __DIR__ . '/api/auth/forgot-password.php';
    exit;
}
if ($path === '/api/auth/verify-otp') {
    require __DIR__ . '/api/auth/verify-otp.php';
    exit;
}
if ($path === '/api/auth/reset-password') {
    require __DIR__ . '/api/auth/reset-password.php';
    exit;
}

// 3. Dashboard Route
if ($path === '/api/dashboard') {
    require __DIR__ . '/api/dashboard/index.php';
    exit;
}

// 4. Scans & History Routes
if ($path === '/api/scans/message') {
    require __DIR__ . '/controllers/scans.php';
    handleMessageScan();
    exit;
}
if ($path === '/api/scans' || $path === '/api/history') {
    require __DIR__ . '/api/scans/index.php';
    exit;
}
if (preg_match('#^/api/scans/(\d+)$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/controllers/scans.php';
    handleScans($method, (int)$matches[1]);
    exit;
}

// 4b. Incoming Links Routes (Notification-Captured URLs)
if ($path === '/api/incoming-links') {
    require __DIR__ . '/controllers/incoming_links.php';
    handleIncomingLinks($method, null, null);
    exit;
}
if (preg_match('#^/api/incoming-links/(\d+)/(scan|save)$#', $path, $matches)) {
    require __DIR__ . '/controllers/incoming_links.php';
    handleIncomingLinks($method, (int)$matches[1], $matches[2]);
    exit;
}
if (preg_match('#^/api/incoming-links/(\d+)$#', $path, $matches)) {
    require __DIR__ . '/controllers/incoming_links.php';
    handleIncomingLinks($method, (int)$matches[1], null);
    exit;
}

// 5. Saved Links Routes
if ($path === '/api/saved') {
    require __DIR__ . '/api/saved/index.php';
    exit;
}
if (preg_match('#^/api/saved/(\d+)$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/api/saved/index.php';
    exit;
}

// 6. Profile Routes
if ($path === '/api/profile') {
    require __DIR__ . '/api/profile/index.php';
    exit;
}

// 7. Settings Routes
if ($path === '/api/settings') {
    require __DIR__ . '/api/settings/index.php';
    exit;
}

// 8. Reports Routes
if ($path === '/api/reports') {
    require __DIR__ . '/api/reports/index.php';
    exit;
}

// 9. Notifications Routes
if ($path === '/api/notifications') {
    require __DIR__ . '/api/notifications/index.php';
    exit;
}
if ($path === '/api/notifications/read-all') {
    $_GET['action'] = 'read-all';
    require __DIR__ . '/api/notifications/index.php';
    exit;
}
if (preg_match('#^/api/notifications/(\d+)/read$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    $_GET['action'] = 'read';
    require __DIR__ . '/api/notifications/index.php';
    exit;
}

// 10. Security Tips Routes
if ($path === '/api/tips') {
    require __DIR__ . '/api/tips/index.php';
    exit;
}
if (preg_match('#^/api/tips/(\d+)$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/api/tips/index.php';
    exit;
}

// 11. Learning Center Routes
if ($path === '/api/learning') {
    require __DIR__ . '/api/learning/index.php';
    exit;
}
if (preg_match('#^/api/learning/(\d+)$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/api/learning/index.php';
    exit;
}

// 12. FAQ Routes
if ($path === '/api/faqs') {
    require __DIR__ . '/api/faqs/index.php';
    exit;
}
if (preg_match('#^/api/faqs/(\d+)$#', $path, $matches)) {
    $_GET['id'] = $matches[1];
    require __DIR__ . '/api/faqs/index.php';
    exit;
}

// 13. Threat Intelligence Status Diagnostic Route
if ($path === '/api/intel/status') {
    require_once __DIR__ . '/services/ThreatIntelService.php';
    $intel = new ThreatIntelService();
    ResponseHelper::success([
        'engines' => $intel->getEngineStatuses()
    ], "Threat Intelligence Engine Status");
    exit;
}

// Fallback: 404 Not Found
ResponseHelper::notFound("Endpoint '$path' not found. Check request method or route path.");
