<?php
/**
 * Verify OTP API Endpoint
 * POST /api/auth/verify-otp
 *
 * Verifies the 6-digit OTP issued by /api/auth/forgot-password:
 * - Enforces 10-minute expiry and maximum 5 failed attempts
 * - Uses SELECT ... FOR UPDATE inside a transaction to prevent race brute-forcing
 * - On success, consumes the OTP hash and returns a short-lived (15 min),
 *   single-use cryptographic reset_grant (storing only its SHA-256 hash)
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../utils/validator.php';
require_once __DIR__ . '/../../utils/PasswordResetHelper.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$email = strtolower(trim((string)($input['email'] ?? '')));
$otp = trim((string)($input['otp'] ?? ''));

if (empty($email) || !Validator::email($email)) {
    ResponseHelper::error("Please enter a valid email address.", 400);
}

if (!PasswordResetHelper::isValidOtpFormat($otp)) {
    ResponseHelper::error("Please enter the valid 6-digit numeric OTP code.", 400);
}

try {
    $pdo = Database::getConnection();
    PasswordResetHelper::ensureSchema($pdo);

    $pdo->beginTransaction();

    $stmt = $pdo->prepare("
        SELECT *
        FROM password_resets
        WHERE LOWER(TRIM(email)) = :email
          AND used = 0
          AND verified_at IS NULL
        ORDER BY id DESC
        LIMIT 1
        FOR UPDATE
    ");
    $stmt->execute([':email' => $email]);
    $row = $stmt->fetch();

    if (!$row || empty($row['otp_hash'])) {
        $pdo->commit();
        ResponseHelper::error("Invalid or expired OTP. Please request a new verification code.", 400);
    }

    $expiresAtRaw = $row['otp_expires_at'] ?? $row['expires_at'] ?? null;
    if (!empty($expiresAtRaw) && strtotime((string)$expiresAtRaw) < time()) {
        $pdo->prepare("UPDATE password_resets SET used = 1, otp_hash = NULL WHERE id = :id")
            ->execute([':id' => $row['id']]);
        $pdo->commit();
        ResponseHelper::error("This OTP has expired (valid for 10 minutes). Please request a new code.", 400);
    }

    $attempts = (int)($row['attempts'] ?? 0);
    if ($attempts >= PasswordResetHelper::MAX_OTP_ATTEMPTS) {
        $pdo->prepare("UPDATE password_resets SET used = 1, otp_hash = NULL WHERE id = :id")
            ->execute([':id' => $row['id']]);
        $pdo->commit();
        ResponseHelper::error("Maximum verification attempts reached. Please request a new OTP.", 429);
    }

    $submittedHash = PasswordResetHelper::hashOtp($email, $otp);
    if (!hash_equals((string)$row['otp_hash'], $submittedHash)) {
        $newAttempts = $attempts + 1;
        $lockedOut = $newAttempts >= PasswordResetHelper::MAX_OTP_ATTEMPTS;

        $updateStmt = $pdo->prepare("
            UPDATE password_resets
            SET attempts = :attempts,
                used = :used,
                otp_hash = :otp_hash
            WHERE id = :id
        ");
        $updateStmt->execute([
            ':attempts' => $newAttempts,
            ':used'     => $lockedOut ? 1 : 0,
            ':otp_hash' => $lockedOut ? null : $row['otp_hash'],
            ':id'       => $row['id'],
        ]);
        $pdo->commit();

        if ($lockedOut) {
            ResponseHelper::error("Maximum 5 incorrect attempts exceeded. This OTP has been invalidated; please request a new code.", 429);
        }

        $remaining = PasswordResetHelper::MAX_OTP_ATTEMPTS - $newAttempts;
        ResponseHelper::error("Incorrect OTP. {$remaining} attempt(s) remaining.", 400);
    }

    // Valid 6-digit OTP -> consume OTP and issue single-use short-lived reset_grant
    $resetGrant = bin2hex(random_bytes(32));
    $grantHash = PasswordResetHelper::hashGrant($resetGrant);
    $grantExpirySql = "DATE_ADD(NOW(), INTERVAL " . PasswordResetHelper::GRANT_EXPIRY_MINUTES . " MINUTE)";

    $verifyStmt = $pdo->prepare("
        UPDATE password_resets
        SET verified_at = NOW(),
            otp_hash = NULL,
            token = NULL,
            reset_grant_hash = :grant_hash,
            reset_grant_expires_at = {$grantExpirySql},
            expires_at = {$grantExpirySql}
        WHERE id = :id
    ");
    $verifyStmt->execute([
        ':grant_hash' => $grantHash,
        ':id'         => $row['id'],
    ]);

    $pdo->commit();

    ResponseHelper::json([
        'email'                    => $email,
        'verified'                 => true,
        'reset_grant'              => $resetGrant,
        'grant_expires_in_minutes' => PasswordResetHelper::GRANT_EXPIRY_MINUTES,
        'message'                  => 'OTP verified. You can now set your new password.'
    ], "OTP verified successfully.");

} catch (Exception $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    ResponseHelper::error("Unable to verify OTP: " . $e->getMessage(), 500);
}
