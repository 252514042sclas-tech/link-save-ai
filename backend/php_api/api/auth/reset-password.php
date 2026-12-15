<?php
/**
 * Reset Password API Endpoint
 * POST /api/auth/reset-password
 *
 * Updates the user's password after /api/auth/verify-otp grants a short-lived,
 * single-use reset_grant. Hashes with PASSWORD_BCRYPT, invalidates all grants/OTPs,
 * and revokes active auth sessions across devices.
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';
require_once __DIR__ . '/../../utils/PasswordResetHelper.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$email = strtolower(trim((string)($input['email'] ?? '')));
$resetGrant = trim((string)($input['reset_grant'] ?? ($input['token'] ?? '')));
$newPassword = (string)($input['new_password'] ?? ($input['password'] ?? ''));

if (empty($email) || !Validator::email($email)) {
    ResponseHelper::error("Account email is required.", 400);
}

if (empty($resetGrant)) {
    ResponseHelper::error("OTP verification is required before resetting your password.", 400);
}

if (empty($newPassword)) {
    ResponseHelper::error("New password is required.", 400);
}

$passwordErrors = [];
if (!Validator::isStrongPassword($newPassword, $passwordErrors)) {
    ResponseHelper::error(
        "Please enter a strong password. " . implode(" ", $passwordErrors),
        422
    );
}

try {
    $pdo = Database::getConnection();
    PasswordResetHelper::ensureSchema($pdo);

    $pdo->beginTransaction();

    $grantHash = PasswordResetHelper::hashGrant($resetGrant);
    $stmt = $pdo->prepare("
        SELECT *
        FROM password_resets
        WHERE LOWER(TRIM(email)) = :email
          AND reset_grant_hash = :grant_hash
        ORDER BY id DESC
        LIMIT 1
        FOR UPDATE
    ");
    $stmt->execute([
        ':email'      => $email,
        ':grant_hash' => $grantHash,
    ]);
    $reset = $stmt->fetch();

    if (!$reset) {
        $pdo->rollBack();
        ResponseHelper::error("Invalid or unverified password reset session. Please verify your OTP again.", 400);
    }

    if ((int)$reset['used'] === 1 || empty($reset['verified_at'])) {
        $pdo->rollBack();
        ResponseHelper::error("This password reset session has already been used or is unverified. Please request a new OTP.", 400);
    }

    $grantExpiry = $reset['reset_grant_expires_at'] ?? $reset['expires_at'] ?? null;
    if (!empty($grantExpiry) && strtotime((string)$grantExpiry) < time()) {
        $pdo->prepare("UPDATE password_resets SET used = 1, otp_hash = NULL, reset_grant_hash = NULL WHERE id = :id")
            ->execute([':id' => $reset['id']]);
        $pdo->commit();
        ResponseHelper::error("Password reset session expired. Please request a new OTP.", 400);
    }

    // Update user password using existing BCrypt implementation
    if (!User::resetPasswordByEmail($email, $newPassword)) {
        $pdo->rollBack();
        ResponseHelper::error("Unable to update password for this account.", 404);
    }

    // Invalidate ALL outstanding OTPs & reset grants for this account
    $pdo->prepare("
        UPDATE password_resets
        SET used = 1, otp_hash = NULL, reset_grant_hash = NULL, token = NULL, code_hash = NULL
        WHERE LOWER(TRIM(email)) = :email
    ")->execute([':email' => $email]);

    // Revoke existing sessions across Android and Website
    $pdo->prepare("UPDATE users SET auth_token = NULL WHERE LOWER(TRIM(email)) = :email")
        ->execute([':email' => $email]);
    try {
        $pdo->prepare("
            DELETE ut FROM user_tokens ut
            INNER JOIN users u ON u.id = ut.user_id
            WHERE LOWER(TRIM(u.email)) = :email
        ")->execute([':email' => $email]);
    } catch (Exception $e) {}

    $pdo->commit();

    ResponseHelper::json([
        'email'   => $email,
        'updated' => true,
        'message' => 'Password updated successfully. You can now sign in with your new password.'
    ], "Password updated successfully. You can now sign in with your new password.");

} catch (Exception $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    ResponseHelper::error("Unable to reset password: " . $e->getMessage(), 500);
}
