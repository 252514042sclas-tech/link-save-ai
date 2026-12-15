<?php
/**
 * Legacy Password Reset Page Replacement
 * Redirects users to the unified Gmail OTP password recovery flow.
 */
http_response_code(410);
?><!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Password Recovery Moved — LinkSafe AI</title>
  <style>
    body { margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #080d1a; color: #e2e8f0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; padding: 20px; }
    .card { max-width: 440px; background: #0f172a; border: 1px solid #1e293b; border-radius: 20px; padding: 32px; text-align: center; }
    h1 { margin: 0 0 10px; font-size: 20px; color: #fff; }
    p { margin: 0 0 20px; font-size: 14px; line-height: 22px; color: #94a3b8; }
    a { display: inline-block; padding: 12px 24px; border-radius: 12px; background: linear-gradient(135deg, #22d3ee, #6366f1); color: #fff; font-weight: 700; text-decoration: none; font-size: 14px; }
  </style>
</head>
<body>
  <div class="card">
    <h1>Gmail OTP Recovery Active</h1>
    <p>LinkSafe AI now uses 6-digit Gmail OTP verification instead of manual reset links. Use Forgot Password in the Android app or website to receive your OTP.</p>
    <a href="/linksafe/forgot-password">Open Forgot Password</a>
  </div>
</body>
</html>
