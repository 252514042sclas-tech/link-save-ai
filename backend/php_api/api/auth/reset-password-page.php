<?php
/**
 * Password Reset Web Page
 * LinkSafe AI
 * 
 * Secure interactive reset page triggered by clicking the link in the email.
 */

require_once __DIR__ . '/../../config/database.php';
require_once __DIR__ . '/../../utils/validator.php';

$pdo = Database::getConnection();
$token = trim($_GET['token'] ?? ($_POST['token'] ?? ''));
$error = null;
$success = false;
$resetRecord = null;

if (empty($token)) {
    $error = "Missing password reset token. Please use the complete link provided in your email.";
} else {
    $tokenHash = hash('sha256', $token);
    $stmt = $pdo->prepare("SELECT * FROM password_resets WHERE (token = :token_hash OR token = :token_plain) LIMIT 1");
    $stmt->execute([':token_hash' => $tokenHash, ':token_plain' => $token]);
    $resetRecord = $stmt->fetch();

    if (!$resetRecord) {
        $error = "This password reset link is invalid or does not exist.";
    } elseif ((int)$resetRecord['used'] === 1) {
        $error = "This password reset link has already been used. Please request a new one if needed.";
    } elseif (!empty($resetRecord['expires_at']) && strtotime($resetRecord['expires_at']) < time()) {
        $error = "This password reset link has expired. For your security, reset links are valid for 60 minutes.";
    }
}

// Handle Form Submission
if ($_SERVER['REQUEST_METHOD'] === 'POST' && !$error && $resetRecord) {
    $newPassword = $_POST['new_password'] ?? '';
    $confirmPassword = $_POST['confirm_password'] ?? '';

    if (empty($newPassword) || empty($confirmPassword)) {
        $error = "Both password fields are required.";
    } elseif ($newPassword !== $confirmPassword) {
        $error = "Passwords do not match. Please verify and retype.";
    } else {
        $pwdErrors = [];
        if (!Validator::isStrongPassword($newPassword, $pwdErrors)) {
            $error = "Password does not meet requirements: " . implode(' ', $pwdErrors);
        } else {
            try {
                $targetEmail = strtolower(trim((string)$resetRecord['email']));
                $pdo->beginTransaction();
                $hash = password_hash($newPassword, PASSWORD_BCRYPT);
                $updateUser = $pdo->prepare("UPDATE users SET password_hash = :hash WHERE LOWER(TRIM(email)) = :email");
                $updateUser->execute([':hash' => $hash, ':email' => $targetEmail]);

                $markUsed = $pdo->prepare("UPDATE password_resets SET used = 1 WHERE id = :id");
                $markUsed->execute([':id' => $resetRecord['id']]);

                // Invalidate existing sessions
                $clearToken = $pdo->prepare("UPDATE users SET auth_token = NULL WHERE LOWER(TRIM(email)) = :email");
                $clearToken->execute([':email' => $targetEmail]);

                $pdo->commit();
                $success = true;
            } catch (Exception $e) {
                $pdo->rollBack();
                $error = "Database error while updating password: " . $e->getMessage();
            }
        }
    }
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Reset Password - LinkSafe AI</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      background: radial-gradient(circle at top, #111a2e 0%, #080d1a 100%);
      color: #e2e8f0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
    }
    .card {
      background: #0f172a;
      border: 1px solid #1e293b;
      border-radius: 24px;
      padding: 40px;
      max-width: 460px;
      width: 100%;
      box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6);
      text-align: center;
    }
    .shield-icon {
      width: 72px;
      height: 72px;
      background: #1e293b;
      border: 2px solid #00E5FF;
      border-radius: 50%;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 36px;
      margin-bottom: 20px;
      box-shadow: 0 0 20px rgba(0, 229, 255, 0.25);
    }
    h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 8px; }
    p.subtitle { font-size: 14px; color: #94a3b8; line-height: 20px; margin-bottom: 24px; }
    .alert {
      padding: 14px;
      border-radius: 12px;
      font-size: 13px;
      line-height: 18px;
      text-align: left;
      margin-bottom: 20px;
    }
    .alert-danger { background: rgba(239, 68, 68, 0.12); border: 1px solid #ef4444; color: #fca5a5; }
    .alert-success { background: rgba(34, 197, 94, 0.12); border: 1px solid #22c55e; color: #86efac; text-align: center; }
    .form-group { text-align: left; margin-bottom: 18px; }
    label { display: block; font-size: 13px; font-weight: 600; color: #94a3b8; margin-bottom: 6px; }
    input[type="password"] {
      width: 100%;
      background: #080d1a;
      border: 1px solid #334155;
      border-radius: 12px;
      padding: 13px 16px;
      font-size: 15px;
      color: #fff;
      outline: none;
      transition: border-color 0.2s;
    }
    input[type="password"]:focus { border-color: #00E5FF; }
    .btn-submit {
      width: 100%;
      background: linear-gradient(135deg, #00E5FF 0%, #0077FF 100%);
      color: #0b111e;
      border: none;
      border-radius: 12px;
      padding: 14px;
      font-size: 16px;
      font-weight: 700;
      cursor: pointer;
      margin-top: 10px;
      box-shadow: 0 4px 14px rgba(0, 229, 255, 0.3);
      transition: opacity 0.2s;
    }
    .btn-submit:hover { opacity: 0.95; }
    .req-list {
      font-size: 11px;
      color: #64748b;
      margin-top: 8px;
      line-height: 16px;
      text-align: left;
    }
  </style>
</head>
<body>
  <div class="card">
    <div class="shield-icon">🛡️</div>
    <h1>LinkSafe AI</h1>
    <p class="subtitle">Secure Password Reset</p>

    <?php if ($success): ?>
      <div class="alert alert-success">
        <h3 style="margin-bottom: 8px; color: #fff;">Password Changed!</h3>
        <p>Your password has been successfully updated. You can now open the LinkSafe AI app and sign in with your new password.</p>
      </div>
    <?php elseif ($error && !$resetRecord): ?>
      <div class="alert alert-danger">
        <strong>Cannot Proceed:</strong><br><?= htmlspecialchars($error) ?>
      </div>
      <p style="font-size: 13px; color: #64748b;">Please request a new reset link from the LinkSafe AI application.</p>
    <?php else: ?>
      <?php if ($error): ?>
        <div class="alert alert-danger"><?= htmlspecialchars($error) ?></div>
      <?php endif; ?>

      <form method="POST">
        <input type="hidden" name="token" value="<?= htmlspecialchars($token) ?>">
        <div class="form-group">
          <label>Account Email</label>
          <input type="text" value="<?= htmlspecialchars($resetRecord['email'] ?? '') ?>" disabled style="width: 100%; background: #0b111e; border: 1px solid #1e293b; border-radius: 12px; padding: 12px 16px; font-size: 14px; color: #00E5FF;">
        </div>

        <div class="form-group">
          <label for="new_password">New Password</label>
          <input type="password" id="new_password" name="new_password" required placeholder="Enter new password">
          <div class="req-list">
            • At least 8 characters<br>
            • Must contain uppercase, lowercase, number, and special character (!@#$%^&*?_-)<br>
          </div>
        </div>

        <div class="form-group">
          <label for="confirm_password">Confirm New Password</label>
          <input type="password" id="confirm_password" name="confirm_password" required placeholder="Confirm new password">
        </div>

        <button type="submit" class="btn-submit">Reset Password</button>
      </form>
    <?php endif; ?>
  </div>
</body>
</html>
