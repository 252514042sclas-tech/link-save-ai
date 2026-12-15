<?php
/**
 * Localhost-Only OTP Development Viewer
 * Only active when MAIL_DRIVER=log (or SMTP unconfigured) AND client is directly localhost (127.0.0.1 / ::1).
 * Strictly blocks any LAN/external IP or forwarded request with 403 Forbidden.
 */

require_once __DIR__ . '/../../services/MailService.php';
require_once __DIR__ . '/../../utils/Env.php';

Env::load();

$remoteAddr = $_SERVER['REMOTE_ADDR'] ?? '';
$hostHeader = strtolower(explode(':', $_SERVER['HTTP_HOST'] ?? '')[0]);
$isLocalIp = in_array($remoteAddr, ['127.0.0.1', '::1'], true);
$isLocalHost = in_array($hostHeader, ['localhost', '127.0.0.1'], true);
$hasForwardHeaders = !empty($_SERVER['HTTP_X_FORWARDED_FOR']) || !empty($_SERVER['HTTP_FORWARDED']) || !empty($_SERVER['HTTP_X_REAL_IP']);

if (!$isLocalIp || !$isLocalHost || $hasForwardHeaders || !MailService::isLocalOtpFallbackEnabled()) {
    http_response_code(403);
    header('Content-Type: text/plain; charset=UTF-8');
    echo "403 Forbidden: Local OTP inbox is restricted to localhost development mode when SMTP is unconfigured.";
    exit;
}

$resolvedApiDir = realpath(__DIR__ . '/../..') ?: dirname(__DIR__, 2);
$logPath = dirname($resolvedApiDir) . DIRECTORY_SEPARATOR . 'logs' . DIRECTORY_SEPARATOR . 'otp_dev_inbox.log';
$rawLog = (file_exists($logPath) && is_readable($logPath)) ? (string)file_get_contents($logPath) : '';
$blocks = array_values(array_filter(array_map('trim', preg_split('/={20,}/', $rawLog))));
$latestBlock = !empty($blocks) ? end($blocks) : '';

$parsed = ['to' => '', 'timestamp' => '', 'expires' => '', 'otp' => ''];
foreach (preg_split('/\r?\n/', $latestBlock) as $line) {
    if (preg_match('/^To\s*:\s*(.+)$/', $line, $m)) $parsed['to'] = trim($m[1]);
    if (preg_match('/^Timestamp\s*:\s*(.+)$/', $line, $m)) $parsed['timestamp'] = trim($m[1]);
    if (preg_match('/^Expires At\s*:\s*(.+)$/', $line, $m)) $parsed['expires'] = trim($m[1]);
    if (preg_match('/^OTP Code\s*:\s*(\d{6})$/', $line, $m)) $parsed['otp'] = trim($m[1]);
}
?><!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta http-equiv="refresh" content="5">
  <title>LinkSafe AI — Local Dev OTP Inbox</title>
  <style>
    body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #080d1a; color: #e2e8f0; padding: 32px 16px; }
    .wrap { max-width: 560px; margin: 0 auto; background: #0f172a; border: 1px solid #1e293b; border-radius: 20px; padding: 28px; box-shadow: 0 20px 40px rgba(0,0,0,0.45); }
    .badge { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; background: rgba(0,229,255,0.12); color: #38bdf8; border: 1px solid rgba(56,189,248,0.35); margin-bottom: 14px; }
    h1 { margin: 0 0 6px; font-size: 21px; color: #fff; }
    p { margin: 0 0 18px; font-size: 13px; color: #94a3b8; line-height: 20px; }
    .box { background: #080d1a; border: 1px solid #1e293b; border-radius: 14px; padding: 20px; text-align: center; }
    .otp { font-family: monospace; font-size: 38px; font-weight: 800; letter-spacing: 8px; color: #00E5FF; margin: 12px 0; }
    .meta { text-align: left; font-size: 13px; color: #94a3b8; line-height: 22px; margin-bottom: 12px; }
    .meta strong { color: #f8fafc; }
    .btn { padding: 10px 18px; border-radius: 10px; background: linear-gradient(135deg, #22d3ee, #6366f1); color: #fff; font-weight: 700; font-size: 13px; border: none; cursor: pointer; }
  </style>
</head>
<body>
  <div class="wrap">
    <div class="badge">LOCALHOST ONLY &bull; LOCAL DEV FALLBACK (AUTO-REFRESHES 5S)</div>
    <h1>LinkSafe AI — Local Dev OTP Inbox</h1>
    <p>Temporary lab-PC inbox while Gmail SMTP credentials are unconfigured. Enter the 6-digit code in the Android app or website.</p>
    <?php if ($parsed['otp'] === ''): ?>
      <div class="box">No OTP requested yet. Tap <strong>Send OTP</strong> in the app or website.</div>
    <?php else: ?>
      <div class="box">
        <div class="meta">
          <div><strong>To:</strong> <?= htmlspecialchars($parsed['to']) ?></div>
          <div><strong>Generated:</strong> <?= htmlspecialchars($parsed['timestamp']) ?></div>
          <div><strong>Expires:</strong> <?= htmlspecialchars($parsed['expires']) ?></div>
        </div>
        <div class="otp"><?= htmlspecialchars(implode(' ', str_split($parsed['otp']))) ?></div>
        <button class="btn" type="button" onclick="navigator.clipboard?.writeText('<?= htmlspecialchars($parsed['otp'], ENT_QUOTES) ?>'); this.textContent='Copied <?= htmlspecialchars($parsed['otp'], ENT_QUOTES) ?>!';">Copy 6-Digit OTP</button>
      </div>
    <?php endif; ?>
  </div>
</body>
</html>
