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
     * Send Password Reset Email with Token & Link
     */
    public static function sendPasswordResetEmail(string $recipientEmail, string $recipientName, string $resetToken): array {
        $config = self::getConfig();
        $baseUrl = rtrim($config['app_base_url'] ?? 'http://172.23.176.196/linksafe_api', '/');
        $resetLink = $baseUrl . "/api/auth/reset-password-page.php?token=" . urlencode($resetToken);

        $subject = "LinkSafe AI - Secure Password Reset Request";
        $htmlBody = self::buildPasswordResetTemplate($recipientName ?: 'LinkSafe User', $recipientEmail, $resetLink);

        return self::sendSmtpMail($recipientEmail, $recipientName, $subject, $htmlBody);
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

        $timeout = 10;
        $context = stream_context_create([
            'ssl' => [
                'verify_peer' => false,
                'verify_peer_name' => false,
                'allow_self_signed' => true
            ]
        ]);

        $connectHost = ($encryption === 'ssl') ? "ssl://$host:$port" : "tcp://$host:$port";
        $socket = @stream_socket_client($connectHost, $errno, $errstr, $timeout, STREAM_CLIENT_CONNECT, $context);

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

        // Headers & Message Body
        $headers = [
            "Date: " . date('r'),
            "From: \"$fromName\" <$fromEmail>",
            "To: \"$toName\" <$toEmail>",
            "Subject: =?UTF-8?B?" . base64_encode($subject) . "?=",
            "MIME-Version: 1.0",
            "Content-Type: text/html; charset=UTF-8",
            "Content-Transfer-Encoding: 8bit",
            "X-Priority: 1 (Highest)",
            "X-Mailer: LinkSafe-AI-Mailer"
        ];

        $data = implode("\r\n", $headers) . "\r\n\r\n" . $htmlBody . "\r\n.";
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
     * Professional Cyber-Themed HTML Email Template
     */
    private static function buildPasswordResetTemplate(string $name, string $email, string $resetLink): string {
        return <<<HTML
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Reset Your LinkSafe AI Password</title>
</head>
<body style="margin: 0; padding: 0; background-color: #0b111e; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #e1e7f0;">
  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background-color: #0b111e; padding: 40px 10px;">
    <tr>
      <td align="center">
        <table role="presentation" width="100%" style="max-width: 580px; background-color: #111a2e; border: 1px solid #1e293b; border-radius: 20px; overflow: hidden; box-shadow: 0 10px 30px rgba(0, 0, 0, 0.5);">
          <!-- Header Banner -->
          <tr>
            <td style="padding: 36px 30px 20px 30px; text-align: center; background: linear-gradient(180deg, rgba(0, 229, 255, 0.1) 0%, rgba(17, 26, 46, 0) 100%);">
              <div style="display: inline-block; width: 64px; height: 64px; border-radius: 50%; background: #0b111e; border: 2px solid #00E5FF; line-height: 64px; font-size: 32px;">
                🛡️
              </div>
              <h1 style="margin: 18px 0 6px 0; font-size: 24px; font-weight: 700; color: #ffffff; letter-spacing: -0.5px;">LinkSafe AI</h1>
              <p style="margin: 0; font-size: 13px; color: #00E5FF; text-transform: uppercase; letter-spacing: 1.5px; font-weight: 600;">Autonomous Threat Protection</p>
            </td>
          </tr>

          <!-- Content Body -->
          <tr>
            <td style="padding: 20px 36px 30px 36px;">
              <h2 style="font-size: 20px; font-weight: 600; color: #ffffff; margin-top: 0; margin-bottom: 12px;">Password Reset Request</h2>
              <p style="font-size: 15px; line-height: 24px; color: #94a3b8; margin: 0 0 18px 0;">
                Hello <strong style="color: #ffffff;">{$name}</strong>,
              </p>
              <p style="font-size: 15px; line-height: 24px; color: #94a3b8; margin: 0 0 24px 0;">
                We received a request to reset the password for your LinkSafe AI account linked to <strong style="color: #00E5FF;">{$email}</strong>. Click the button below to choose a new, secure password:
              </p>

              <!-- Reset Button -->
              <table role="presentation" cellspacing="0" cellpadding="0" style="margin: 28px 0;">
                <tr>
                  <td align="center" style="border-radius: 12px; background: linear-gradient(135deg, #00E5FF 0%, #0088FF 100%); box-shadow: 0 4px 14px rgba(0, 229, 255, 0.35);">
                    <a href="{$resetLink}" target="_blank" style="display: inline-block; padding: 14px 32px; font-size: 15px; font-weight: 700; color: #0b111e; text-decoration: none; border-radius: 12px;">Reset My Password</a>
                  </td>
                </tr>
              </table>

              <p style="font-size: 13px; line-height: 20px; color: #64748b; margin: 24px 0 10px 0;">
                Button not working? Copy and paste this secure link directly into your browser:
              </p>
              <p style="font-size: 12px; line-height: 18px; word-break: break-all; background: #0b111e; border: 1px solid #1e293b; border-radius: 8px; padding: 10px 14px; margin: 0 0 24px 0;">
                <a href="{$resetLink}" style="color: #38bdf8; text-decoration: underline;">{$resetLink}</a>
              </p>

              <div style="border-left: 3px solid #f59e0b; background: rgba(245, 158, 11, 0.08); border-radius: 0 8px 8px 0; padding: 12px 16px; margin: 20px 0;">
                <p style="margin: 0; font-size: 13px; line-height: 18px; color: #fbbf24;">
                  <strong>Security Notice:</strong> This link is active for <strong>60 minutes</strong> and can only be used once. If you did not make this request, you can safely disregard this message; your account remains secure.
                </p>
              </div>
            </td>
          </tr>

          <!-- Footer -->
          <tr>
            <td style="padding: 20px 36px 30px 36px; border-top: 1px solid #1e293b; text-align: center;">
              <p style="font-size: 12px; color: #475569; margin: 0 0 6px 0;">LinkSafe AI &copy; " . date('Y') . " • Autonomous Threat Intelligence System</p>
              <p style="font-size: 11px; color: #334155; margin: 0;">Securing links, credentials, and digital privacy in real-time.</p>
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
