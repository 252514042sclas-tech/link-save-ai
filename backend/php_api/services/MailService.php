<?php
/**
 * Mail Service (Native Pure-PHP SMTP Client)
 * LinkSafe AI Backend
 * 
 * Securely delivers transactional emails (Password Reset, Threat Alerts)
 * via authenticated SMTP (Gmail, Brevo, SendGrid, etc.) over TLS/SSL.
 */

class MailService {
    private static ?array $config = null;

    private static function getConfig(): array {
        if (self::$config === null) {
            $path = __DIR__ . '/../config/mail.php';
            self::$config = file_exists($path) ? require $path : [];
        }
        return self::$config;
    }

    /**
     * Returns true when server-side SMTP credentials (MAIL_USERNAME & MAIL_PASSWORD) are configured.
     */
    public static function isSmtpConfigured(): bool {
        $config = self::getConfig();
        $driver = strtolower(trim((string)($config['driver'] ?? 'smtp')));
        $username = trim((string)($config['username'] ?? ''));
        $password = trim((string)($config['password'] ?? ''));
        return $driver !== 'log' && $username !== '' && $password !== '';
    }

    /**
     * Returns true when local lab/development OTP fallback is enabled (MAIL_DRIVER=log or empty SMTP creds).
     */
    public static function isLocalOtpFallbackEnabled(): bool {
        $config = self::getConfig();
        $driver = strtolower(trim((string)($config['driver'] ?? 'smtp')));
        $username = trim((string)($config['username'] ?? ''));
        $password = trim((string)($config['password'] ?? ''));
        return $driver === 'log' || $username === '' || $password === '';
    }

    /**
     * Send 6-Digit Gmail OTP Email (or write to restricted local dev inbox when local fallback is active).
     */
    public static function sendPasswordResetOtpEmail(
        string $recipientEmail,
        string $recipientName,
        string $otp
    ): array {
        $subject = "LinkSafe AI - Your Password Reset Verification Code";
        $safeName = htmlspecialchars($recipientName ?: 'LinkSafe User', ENT_QUOTES, 'UTF-8');
        $safeEmail = htmlspecialchars($recipientEmail, ENT_QUOTES, 'UTF-8');
        $safeOtp = htmlspecialchars($otp, ENT_QUOTES, 'UTF-8');
        $htmlBody = self::buildOtpEmailTemplate($safeName, $safeEmail, $safeOtp);

        if (self::isLocalOtpFallbackEnabled()) {
            return self::writeLocalDevOtpEmail($recipientEmail, $recipientName, $otp, $subject, $htmlBody);
        }

        $res = self::sendSmtpMail($recipientEmail, $recipientName, $subject, $htmlBody);
        $res['delivery_mode'] = 'smtp';
        return $res;
    }

    private static function writeLocalDevOtpEmail(
        string $toEmail,
        string $toName,
        string $otp,
        string $subject,
        string $htmlBody
    ): array {
        $resolvedServiceDir = realpath(__DIR__) ?: __DIR__;
        $logDir = dirname($resolvedServiceDir, 2) . DIRECTORY_SEPARATOR . 'logs';
        if (!is_dir($logDir) && !@mkdir($logDir, 0750, true) && !is_dir($logDir)) {
            return [
                'success' => false,
                'delivery_mode' => 'local_dev',
                'message' => 'Could not initialize local dev OTP directory (backend/logs).'
            ];
        }

        $htaccessPath = $logDir . DIRECTORY_SEPARATOR . '.htaccess';
        if (!file_exists($htaccessPath)) {
            @file_put_contents($htaccessPath, "<IfModule mod_authz_core.c>\n    Require all denied\n</IfModule>\n<IfModule !mod_authz_core.c>\n    Deny from all\n</IfModule>\n");
        }

        $timestamp = date('Y-m-d H:i:s T');
        $expiresAt = date('Y-m-d H:i:s T', time() + 600);
        $entry = implode("\n", [
            "========================================================================",
            "Timestamp     : {$timestamp}",
            "Delivery Mode : LOCAL_DEV (MAIL_DRIVER=log / SMTP not configured)",
            "To            : " . ($toName ?: 'User') . " <{$toEmail}>",
            "Subject       : {$subject}",
            "Expires At    : {$expiresAt}",
            "OTP Code      : {$otp}",
            "========================================================================",
            ""
        ]);

        $logFile = $logDir . DIRECTORY_SEPARATOR . 'otp_dev_inbox.log';
        $written = @file_put_contents($logFile, $entry, FILE_APPEND | LOCK_EX);
        $htmlFile = $logDir . DIRECTORY_SEPARATOR . 'latest_otp_email.html';
        @file_put_contents($htmlFile, $htmlBody, LOCK_EX);

        if ($written === false) {
            return [
                'success' => false,
                'delivery_mode' => 'local_dev',
                'message' => 'Failed to write OTP to local development inbox.'
            ];
        }

        return [
            'success' => true,
            'delivery_mode' => 'local_dev',
            'message' => 'Local lab OTP saved.'
        ];
    }

    /**
     * Pure-PHP SMTP Socket Client
     */
    public static function sendSmtpMail(string $toEmail, string $toName, string $subject, string $htmlBody): array {
        $config = self::getConfig();
        $host = trim($config['host'] ?? 'smtp.gmail.com');
        $port = (int)($config['port'] ?? 587);
        $encryption = strtolower($config['encryption'] ?? 'tls');
        $username = trim($config['username'] ?? '');
        $password = trim($config['password'] ?? '');
        if (str_contains(strtolower($host), 'gmail.com')) {
            // Strip optional spaces in Google 16-character App Passwords
            $password = preg_replace('/\s+/', '', $password);
        }
        $fromEmail = trim($config['from_address'] ?? '');
        if (empty($fromEmail) || $fromEmail === 'no-reply@linksafeai.com') {
            $fromEmail = !empty($username) ? $username : 'no-reply@linksafeai.com';
        }
        $fromName = trim($config['from_name'] ?? 'LinkSafe AI Security');

        // Check if credentials are configured
        if (empty($username) || empty($password)) {
            $msg = "SMTP credentials not configured. Please configure MAIL_USERNAME and MAIL_PASSWORD in backend/.env or your environment variables.";
            error_log("[LinkSafe AI Mailer] " . $msg);
            return [
                'success' => false,
                'message' => $msg
            ];
        }

        $timeout = 12;
        $context = stream_context_create([
            'ssl' => [
                'peer_name' => $host,
                'verify_peer' => false,
                'verify_peer_name' => false,
                'allow_self_signed' => true
            ]
        ]);

        $scheme = ($encryption === 'ssl') ? 'ssl' : 'tcp';
        $socket = @stream_socket_client("{$scheme}://{$host}:{$port}", $errno, $errstr, $timeout, STREAM_CLIENT_CONNECT, $context);
        if (!$socket) {
            $ipv4 = @gethostbyname($host);
            if ($ipv4 && $ipv4 !== $host) {
                $socket = @stream_socket_client("{$scheme}://{$ipv4}:{$port}", $errno, $errstr, $timeout, STREAM_CLIENT_CONNECT, $context);
            }
        }

        if (!$socket) {
            $error = "Failed to connect to mail server ($host:$port): $errstr ($errno)";
            error_log("[LinkSafe AI Mailer] " . $error);
            return ['success' => false, 'message' => $error];
        }

        stream_set_timeout($socket, $timeout);

        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '220')) {
            fclose($socket);
            return ['success' => false, 'message' => "Mail server greeting failed: $response"];
        }

        // EHLO
        $clientHost = gethostname() ?: 'localhost';
        self::writeSmtpCommand($socket, "EHLO $clientHost");
        $response = self::readSmtpResponse($socket);

        // STARTTLS if on port 587
        if ($encryption === 'tls') {
            self::writeSmtpCommand($socket, "STARTTLS");
            $response = self::readSmtpResponse($socket);
            if (!str_starts_with($response, '220')) {
                fclose($socket);
                return ['success' => false, 'message' => "STARTTLS failed: $response"];
            }

            $cryptoMethod = STREAM_CRYPTO_METHOD_TLS_CLIENT;
            if (defined('STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT')) {
                $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_2_CLIENT;
            }
            if (defined('STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT')) {
                $cryptoMethod |= STREAM_CRYPTO_METHOD_TLSv1_3_CLIENT;
            }

            if (!stream_socket_enable_crypto($socket, true, $cryptoMethod)) {
                fclose($socket);
                return ['success' => false, 'message' => "TLS handshake with mail server failed."];
            }

            self::writeSmtpCommand($socket, "EHLO $clientHost");
            $response = self::readSmtpResponse($socket);
        }

        // AUTH LOGIN
        self::writeSmtpCommand($socket, "AUTH LOGIN");
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '334')) {
            fclose($socket);
            return ['success' => false, 'message' => "AUTH LOGIN rejected: $response"];
        }

        self::writeSmtpCommand($socket, base64_encode($username));
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '334')) {
            fclose($socket);
            return ['success' => false, 'message' => "Username rejected by mail server: $response"];
        }

        self::writeSmtpCommand($socket, base64_encode($password));
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '235')) {
            fclose($socket);
            return ['success' => false, 'message' => "Authentication failed. Invalid mail username or app password: $response"];
        }

        // MAIL FROM
        self::writeSmtpCommand($socket, "MAIL FROM:<$fromEmail>");
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '250')) {
            fclose($socket);
            return ['success' => false, 'message' => "MAIL FROM rejected: $response"];
        }

        // RCPT TO
        self::writeSmtpCommand($socket, "RCPT TO:<$toEmail>");
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '250') && !str_starts_with($response, '251')) {
            fclose($socket);
            return ['success' => false, 'message' => "Recipient rejected ($toEmail): $response"];
        }

        // DATA
        self::writeSmtpCommand($socket, "DATA");
        $response = self::readSmtpResponse($socket);
        if (!str_starts_with($response, '354')) {
            fclose($socket);
            return ['success' => false, 'message' => "DATA command rejected: $response"];
        }

        // Sanitize header display names and normalize body to RFC-5322 CRLF + dot-stuffing
        $cleanFromName = str_replace(["\r", "\n", '"'], '', $fromName ?: 'LinkSafe AI Security');
        $cleanToName = str_replace(["\r", "\n", '"'], '', $toName ?: 'LinkSafe User');
        $fromDomain = str_contains($fromEmail, '@') ? substr(strrchr($fromEmail, '@'), 1) : 'linksafeai.local';
        $messageId = '<' . bin2hex(random_bytes(12)) . '@' . $fromDomain . '>';

        $headers = [
            "Date: " . date('r'),
            "Message-ID: {$messageId}",
            "From: =?UTF-8?B?" . base64_encode($cleanFromName) . "?= <{$fromEmail}>",
            "To: =?UTF-8?B?" . base64_encode($cleanToName) . "?= <{$toEmail}>",
            "Subject: =?UTF-8?B?" . base64_encode($subject) . "?=",
            "MIME-Version: 1.0",
            "Content-Type: text/html; charset=UTF-8",
            "Content-Transfer-Encoding: 8bit",
            "X-Priority: 1 (Highest)",
            "X-Mailer: LinkSafe-AI-Mailer"
        ];

        $normalizedBody = preg_replace("/\r\n|\r|\n/", "\r\n", $htmlBody);
        $stuffedBody = preg_replace('/^\./m', '..', $normalizedBody);
        $data = implode("\r\n", $headers) . "\r\n\r\n" . $stuffedBody . "\r\n.";
        self::writeSmtpCommand($socket, $data);
        $response = self::readSmtpResponse($socket);

        self::writeSmtpCommand($socket, "QUIT");
        fclose($socket);

        if (!str_starts_with($response, '250')) {
            return ['success' => false, 'message' => "Message rejected by server: $response"];
        }

        return ['success' => true, 'message' => "Email delivered successfully."];
    }

    private static function writeSmtpCommand($socket, string $cmd): void {
        fwrite($socket, $cmd . "\r\n");
    }

    private static function readSmtpResponse($socket): string {
        $response = '';
        while (($line = fgets($socket, 512)) !== false) {
            $response .= $line;
            if (preg_match('/^\d{3}\s/', $line)) {
                break;
            }
        }
        return trim($response);
    }

    /**
     * Professional Cyber-Themed 6-Digit Gmail OTP HTML Email Template
     */
    private static function buildOtpEmailTemplate(string $name, string $email, string $otp): string {
        $spacedOtp = implode(' ', str_split($otp));
        return <<<HTML
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Your LinkSafe AI Verification Code</title>
</head>
<body style="margin: 0; padding: 0; background-color: #0b111e; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #e1e7f0;">
  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background-color: #0b111e; padding: 40px 10px;">
    <tr>
      <td align="center">
        <table role="presentation" width="100%" style="max-width: 560px; background-color: #111a2e; border: 1px solid #1e293b; border-radius: 20px; overflow: hidden; box-shadow: 0 10px 30px rgba(0, 0, 0, 0.5);">
          <tr>
            <td style="padding: 36px 30px 20px 30px; text-align: center; background: linear-gradient(180deg, rgba(0, 229, 255, 0.1) 0%, rgba(17, 26, 46, 0) 100%);">
              <div style="display: inline-block; width: 64px; height: 64px; border-radius: 50%; background: #0b111e; border: 2px solid #00E5FF; line-height: 64px; font-size: 32px;">
                🛡️
              </div>
              <h1 style="margin: 18px 0 6px 0; font-size: 24px; font-weight: 700; color: #ffffff; letter-spacing: -0.5px;">LinkSafe AI</h1>
              <p style="margin: 0; font-size: 13px; color: #00E5FF; text-transform: uppercase; letter-spacing: 1.5px; font-weight: 600;">Password Recovery OTP</p>
            </td>
          </tr>

          <tr>
            <td style="padding: 20px 36px 30px 36px;">
              <h2 style="font-size: 20px; font-weight: 600; color: #ffffff; margin-top: 0; margin-bottom: 12px;">Verification Code</h2>
              <p style="font-size: 15px; line-height: 24px; color: #94a3b8; margin: 0 0 18px 0;">
                Hello <strong style="color: #ffffff;">{$name}</strong>,
              </p>
              <p style="font-size: 15px; line-height: 24px; color: #94a3b8; margin: 0 0 24px 0;">
                Enter the 6-digit verification code below in the LinkSafe AI app or website to reset the password for <strong style="color: #00E5FF;">{$email}</strong>:
              </p>

              <div style="background: #0b111e; border: 2px solid #00E5FF; border-radius: 16px; padding: 24px 16px; margin: 24px 0; text-align: center;">
                <p style="margin: 0 0 8px 0; font-size: 11px; text-transform: uppercase; letter-spacing: 1.5px; color: #94a3b8;">One-Time Verification Code</p>
                <p style="margin: 0; font-family: 'Courier New', Courier, monospace; font-size: 34px; font-weight: 800; letter-spacing: 6px; color: #00E5FF;">{$spacedOtp}</p>
              </div>

              <div style="border-left: 3px solid #f59e0b; background: rgba(245, 158, 11, 0.08); border-radius: 0 8px 8px 0; padding: 12px 16px; margin: 20px 0;">
                <p style="margin: 0; font-size: 13px; line-height: 18px; color: #fbbf24;">
                  <strong>Security Notice:</strong> This OTP expires in <strong>10 minutes</strong> and allows up to <strong>5 verification attempts</strong>. Never share this code with anyone.
                </p>
              </div>
            </td>
          </tr>

          <tr>
            <td style="padding: 20px 36px 30px 36px; border-top: 1px solid #1e293b; text-align: center;">
              <p style="font-size: 12px; color: #475569; margin: 0 0 6px 0;">LinkSafe AI &copy; " . date('Y') . " • Autonomous Threat Intelligence System</p>
              <p style="font-size: 11px; color: #334155; margin: 0;">If you did not request a password reset, you can safely ignore this email.</p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>
HTML;
    }
}
