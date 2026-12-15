<?php
/**
 * Forgot Password — Send 6-Digit Gmail OTP
 * POST /api/auth/forgot-password
 *
 * Security behavior:
 * - Enforces 60-second resend cooldown and 15-minute request ceiling
 * - Generates CSPRNG 6-digit OTP using random_int()
 * - Stores ONLY contextual SHA-256 OTP hash (never plaintext) with 10-min expiry
 * - Invalidates any prior active OTPs or reset grants for the account
 * - Delivers the OTP exclusively via authenticated Gmail SMTP (STARTTLS port 587)
 * - Never exposes OTPs in API JSON responses or logs, and avoids account enumeration
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../services/MailService.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';
require_once __DIR__ . '/../../utils/PasswordResetHelper.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$email = strtolower(trim((string)($input['email'] ?? '')));

if (empty($email)) {
    ResponseHelper::error("Email address is required.", 400);
}

if (!Validator::email($email)) {
    ResponseHelper::error("Please enter a valid email address.", 400);
}

$isLocalDevFallback = MailService::isLocalOtpFallbackEnabled();
$neutralMessage = $isLocalDevFallback
    ? "Local lab mode active (Gmail SMTP not configured). Open http://localhost/linksafe_api/api/auth/local-otp-inbox.php on this PC (or backend/logs/otp_dev_inbox.log) to get the 6-digit OTP."
    : "If an account is associated with this email, a 6-digit verification code has been sent via Gmail.";
$responseStatus = $isLocalDevFallback ? 'otp_logged_local' : 'otp_sent';

try {
    $pdo = Database::getConnection();
    PasswordResetHelper::ensureSchema($pdo);

    // Enforce 60-second resend cooldown & 15-minute request limit
    $rateCheck = PasswordResetHelper::checkRequestRateLimit($pdo, $email);
    if (!$rateCheck['allowed']) {
        ResponseHelper::error($rateCheck['message'], 429, [
            'retry_after' => $rateCheck['retry_after']
        ]);
    }

    // Lookup user account without disclosing existence to callers
    $user = User::findByEmail($email);
    if (!$user) {
        ResponseHelper::json([
            'email'                   => $email,
            'status'                  => $responseStatus,
            'resend_cooldown_seconds' => PasswordResetHelper::RESEND_COOLDOWN_SECONDS,
            'otp_expires_in_minutes'  => PasswordResetHelper::OTP_EXPIRY_MINUTES,
            'message'                 => $neutralMessage
        ], $neutralMessage);
        exit;
    }

    $pdo->beginTransaction();

    // Invalidate older OTPs and unused reset grants for this email
    $invalidateStmt = $pdo->prepare("
        UPDATE password_resets
        SET used = 1, otp_hash = NULL, reset_grant_hash = NULL
        WHERE LOWER(TRIM(email)) = :email AND used = 0
    ");
    $invalidateStmt->execute([':email' => $email]);

    // Generate cryptographically random 6-digit OTP and store only contextual SHA-256 hash
    $otp = PasswordResetHelper::generateSixDigitOtp();
    $otpHash = PasswordResetHelper::hashOtp($email, $otp);
    $otpExpMinutes = PasswordResetHelper::OTP_EXPIRY_MINUTES;
    $cooldownSec = PasswordResetHelper::RESEND_COOLDOWN_SECONDS;

    $insertStmt = $pdo->prepare("
        INSERT INTO password_resets (
            email, token, otp_hash, code_hash, expires_at, otp_expires_at,
            resend_available_at, verified_at, reset_grant_hash, reset_grant_expires_at, used, attempts
        ) VALUES (
            :email, NULL, :otp_hash, NULL,
            DATE_ADD(NOW(), INTERVAL {$otpExpMinutes} MINUTE),
            DATE_ADD(NOW(), INTERVAL {$otpExpMinutes} MINUTE),
            DATE_ADD(NOW(), INTERVAL {$cooldownSec} SECOND),
            NULL, NULL, NULL, 0, 0
        )
    ");
    $insertStmt->execute([
        ':email'    => $email,
        ':otp_hash' => $otpHash
    ]);

    // Deliver 6-digit OTP via Gmail SMTP or local lab fallback (rollback if delivery fails)
    $mailResult = MailService::sendPasswordResetOtpEmail($email, $user['name'] ?? 'User', $otp);
    if (!$mailResult['success']) {
        $pdo->rollBack();
        ResponseHelper::error("Unable to send Gmail OTP: " . $mailResult['message'], 500);
    }

    $pdo->commit();

    ResponseHelper::json([
        'email'                   => $email,
        'status'                  => $responseStatus,
        'resend_cooldown_seconds' => PasswordResetHelper::RESEND_COOLDOWN_SECONDS,
        'otp_expires_in_minutes'  => PasswordResetHelper::OTP_EXPIRY_MINUTES,
        'message'                 => $neutralMessage
    ], $neutralMessage);

} catch (Exception $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    ResponseHelper::error("Unable to process OTP request: " . $e->getMessage(), 500);
}
