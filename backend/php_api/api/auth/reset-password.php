<?php
/**
 * Reset Password API Endpoint
 * POST /api/auth/reset-password
 * 
 * Verifies valid unexpired, single-use token, validates strong password,
 * hashes new password with PASSWORD_BCRYPT, marks token as used, and
 * invalidates previous authentication sessions.
 */

require_once __DIR__ . '/../../config/cors.php';
require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../services/response_helper.php';
require_once __DIR__ . '/../../models/User.php';
require_once __DIR__ . '/../../utils/validator.php';

handleCors();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    ResponseHelper::error("Method not allowed", 405);
}

$input = ResponseHelper::getJsonInput();
$token = trim($input['token'] ?? '');
$newPassword = $input['new_password'] ?? ($input['password'] ?? '');

if (empty($token)) {
    ResponseHelper::error("A valid password reset token is required.", 400);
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

    // Check token hash (or plaintext fallback)
    $tokenHash = hash('sha256', $token);
    $stmt = $pdo->prepare("
        SELECT * FROM password_resets 
        WHERE (token = :token_hash OR token = :token_plain) 
        LIMIT 1
    ");
    $stmt->execute([
        ':token_hash'  => $tokenHash,
        ':token_plain' => $token
    ]);
    $reset = $stmt->fetch();

    if (!$reset) {
        ResponseHelper::error("Invalid or nonexistent password reset token.", 400);
    }

    if ((int)$reset['used'] === 1) {
        ResponseHelper::error("This password reset token has already been used.", 400);
    }

    if (!empty($reset['expires_at']) && strtotime($reset['expires_at']) < time()) {
        ResponseHelper::error("Password reset token has expired. Reset links are valid for 60 minutes.", 400);
    }

    $targetEmail = strtolower(trim((string)$reset['email']));

    $pdo->beginTransaction();

    // Update password with BCRYPT hash
    User::resetPasswordByEmail($targetEmail, $newPassword);

    // Mark token used (prevents reuse)
    $markUsed = $pdo->prepare("UPDATE password_resets SET used = 1 WHERE id = :id");
    $markUsed->execute([':id' => $reset['id']]);

    // Invalidate existing sessions across all devices
    $clearSessions = $pdo->prepare("UPDATE users SET auth_token = NULL WHERE LOWER(TRIM(email)) = :email");
    $clearSessions->execute([':email' => $targetEmail]);
    try {
        $clearMulti = $pdo->prepare("DELETE ut FROM user_tokens ut INNER JOIN users u ON u.id = ut.user_id WHERE LOWER(TRIM(u.email)) = :email");
        $clearMulti->execute([':email' => $targetEmail]);
    } catch (Exception $e) {}

    $pdo->commit();

    ResponseHelper::json([
        'email'   => $targetEmail,
        'updated' => true
    ], "Password reset successfully. You can now login with your new credentials.");

} catch (Exception $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    ResponseHelper::error("Unable to reset password: " . $e->getMessage(), 500);
}
