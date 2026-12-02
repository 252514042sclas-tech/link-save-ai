<?php
/**
 * Forgot Password API Endpoint
 * POST /api/auth/forgot-password
 * 
 * Verifies email registration, enforces rate-limiting, generates a secure
 * random token, stores ONLY its SHA-256 hash in password_resets with 60-minute
 * expiry, and delivers a genuine password reset email via Gmail SMTP.
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../services/MailService.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$email = strtolower(trim($input['email'] ?? ''));

if (empty($email)) {
    ResponseHelper::error("Email address is required.", 400);
}

if (!Validator::email($email)) {
    ResponseHelper::error("Please enter a valid email address.", 400);
}

// 1. Pre-flight Check: Ensure SMTP credentials exist in environment/.env
$mailConfig = require __DIR__ . '/../../config/mail.php';
if (empty($mailConfig['username']) || empty($mailConfig['password'])) {
    ResponseHelper::error(
        "Email delivery failed: SMTP credentials not configured. Please specify MAIL_USERNAME and MAIL_PASSWORD in backend/.env.",
        500
    );
}

try {
    $pdo = Database::getConnection();

    // 2. Rate Limiting: Prevent abuse (max 4 requests per 15 minutes, 30s cooldown between requests)
    $rateStmt = $pdo->prepare("
        SELECT COUNT(*) as total_recent, 
               MAX(created_at) as last_request_time 
        FROM password_resets 
        WHERE email = :email AND created_at > DATE_SUB(NOW(), INTERVAL 15 MINUTE)
    ");
    $rateStmt->execute([':email' => $email]);
    $rateInfo = $rateStmt->fetch();

    if ($rateInfo && (int)$rateInfo['total_recent'] >= 4) {
        ResponseHelper::error("Too many password reset requests. Please wait a few minutes before trying again.", 429);
    }

    if ($rateInfo && !empty($rateInfo['last_request_time'])) {
        $lastTime = strtotime($rateInfo['last_request_time']);
        if ((time() - $lastTime) < 30) {
            ResponseHelper::error("A password reset email was recently requested. Please check your inbox or wait 30 seconds.", 429);
        }
    }

    // 3. User Lookup
    $user = User::findByEmail($email);

    // Privacy & Anti-Enumeration: If user does not exist, return generic success without revealing existence
    if (!$user) {
        ResponseHelper::json([
            'email'   => $email,
            'status'  => 'dispatched',
            'message' => 'If an account is associated with this email, password reset instructions have been sent.'
        ], "Password reset instructions have been sent to your email.");
        exit;
    }

    // 4. Invalidate any older unused tokens for this account
    $invalidateStmt = $pdo->prepare("UPDATE password_resets SET used = 1 WHERE email = :email AND used = 0");
    $invalidateStmt->execute([':email' => $email]);

    // 5. Generate cryptographically secure random token (32 bytes = 64 hex characters)
    $plainToken = bin2hex(random_bytes(32));

    // 6. Store ONLY a secure SHA-256 hash in the database (never the raw plaintext token)
    $tokenHash = hash('sha256', $plainToken);

    $insertStmt = $pdo->prepare("
        INSERT INTO password_resets (email, token, expires_at, used) 
        VALUES (:email, :token, DATE_ADD(NOW(), INTERVAL 1 HOUR), 0)
    ");
    $insertStmt->execute([
        ':email' => $email,
        ':token' => $tokenHash
    ]);

    // 7. Deliver Genuine Password Reset Email with plainToken
    $mailResult = MailService::sendPasswordResetEmail($email, $user['name'] ?? 'User', $plainToken);

    if (!$mailResult['success']) {
        ResponseHelper::error("Email delivery failed: " . $mailResult['message'], 500);
    }

    ResponseHelper::json([
        'email'   => $email,
        'status'  => 'dispatched',
        'message' => 'Password reset instructions have been sent to your email.'
    ], "Password reset instructions have been sent to your email.");

} catch (Exception $e) {
    ResponseHelper::error("Unable to process password reset: " . $e->getMessage(), 500);
}
