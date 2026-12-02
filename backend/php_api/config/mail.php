<?php
/**
 * Email & SMTP Service Configuration
 * LinkSafe AI Backend
 * 
 * To send real password reset emails to users (including Gmail addresses):
 * 1. Using Gmail:
 *    - Host: smtp.gmail.com
 *    - Port: 587 (TLS) or 465 (SSL)
 *    - Username: your_gmail_address@gmail.com
 *    - Password: your 16-character Google Account App Password
 *      (generate at https://myaccount.google.com/apppasswords)
 * 2. Using Brevo / SendGrid / Mailjet / Custom SMTP:
 *    - Fill in your host, port, username, and password.
 */

require_once __DIR__ . '/../utils/Env.php';

return [
    'driver'       => Env::get('MAIL_DRIVER', 'smtp'), // 'smtp' or 'log'
    'host'         => Env::get('MAIL_HOST', 'smtp.gmail.com'),
    'port'         => (int)(Env::get('MAIL_PORT', 587)),
    'encryption'   => Env::get('MAIL_ENCRYPTION', 'tls'), // 'tls' or 'ssl'
    'username'     => Env::get('MAIL_USERNAME', ''),
    'password'     => Env::get('MAIL_PASSWORD', ''),
    'from_address' => Env::get('MAIL_FROM_ADDRESS', 'no-reply@linksafeai.com'),
    'from_name'    => Env::get('MAIL_FROM_NAME', 'LinkSafe AI Security'),
    'app_base_url' => Env::get('APP_BASE_URL', 'http://172.23.176.196/linksafe_api')
];
