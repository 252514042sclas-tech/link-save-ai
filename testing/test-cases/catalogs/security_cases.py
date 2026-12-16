"""300 unique Security & Vulnerability test cases (SEC-001 to SEC-300) mapped to LinkSafe AI OWASP & MASVS surface."""

from typing import List, Dict


def _make(
    idx: int,
    module: str,
    testing_type: str,
    scenario: str,
    preconditions: str,
    steps: str,
    test_data: str,
    expected: str,
    priority: str = "High",
    severity: str = "High",
    automation: str = "Automated - Security",
    remarks: str = "",
) -> Dict[str, str]:
    return {
        "Test Case ID": f"SEC-{idx:03d}",
        "Platform": "Full Stack (Android + React + PHP + FastAPI + MySQL)",
        "Module": module,
        "Testing Type": testing_type,
        "Test Scenario": scenario,
        "Preconditions": preconditions,
        "Test Steps": steps,
        "Test Data": test_data,
        "Expected Result": expected,
        "Actual Result": "",
        "Execution Status": "Not Executed",
        "Priority": priority,
        "Severity": severity,
        "Automation Status": automation,
        "Evidence Reference": "",
        "Remarks": remarks,
    }


def build_security_cases() -> List[Dict[str, str]]:
    cases: List[Dict[str, str]] = []
    idx = 1

    def add(module, ttype, scenario, pre, steps, data, exp, pri="High", sev="High", auto="Automated - Security", rem=""):
        nonlocal idx
        cases.append(_make(idx, module, ttype, scenario, pre, steps, data, exp, pri, sev, auto, rem))
        idx += 1

    # 1. Broken Access Control & Cross-User IDOR (SEC-001 .. SEC-035) -> 35 cases
    protected_gets = [
        ("GET", "/api/auth/me", "User profile identity endpoint"),
        ("GET", "/api/dashboard", "User dashboard KPIs"),
        ("GET", "/api/scans", "Scan history collection"),
        ("GET", "/api/history", "Scan history alias"),
        ("GET", "/api/scans/1", "Single scan detail lookup"),
        ("GET", "/api/incoming-links", "Captured incoming links"),
        ("GET", "/api/saved", "Bookmarked links collection"),
        ("GET", "/api/profile", "Account profile"),
        ("GET", "/api/settings", "Account preferences"),
        ("GET", "/api/reports", "User submitted phishing reports"),
        ("GET", "/api/notifications", "Security alerts feed"),
    ]
    for m, ep, desc in protected_gets:
        add(
            "Broken Access Control (AuthN Gate)",
            "API Authorization",
            f"Unauthenticated {m} {ep} ({desc}) MUST return HTTP 401",
            "Local PHP API active",
            f"1. Send {m} {ep} without Authorization header or auth_token query.",
            "No credentials",
            "Returns HTTP 401 Unauthorized without exposing user data.",
            "Critical", "Critical",
        )

    protected_writes = [
        ("POST", "/api/scans", '{"url":"https://github.com"}'),
        ("POST", "/api/scans/message", '{"message":"Hello"}'),
        ("DELETE", "/api/scans/1", ""),
        ("DELETE", "/api/scans", ""),
        ("POST", "/api/incoming-links", '{"url":"https://github.com","source_app":"WhatsApp"}'),
        ("POST", "/api/incoming-links/1/scan", "{}"),
        ("POST", "/api/incoming-links/1/save", "{}"),
        ("DELETE", "/api/incoming-links/1", ""),
        ("POST", "/api/saved", '{"scan_id":1}'),
        ("DELETE", "/api/saved/1", ""),
        ("PUT", "/api/profile", '{"name":"Attacker"}'),
        ("PUT", "/api/settings", '{"dark_mode_enabled":1}'),
        ("POST", "/api/reports", '{"url":"https://bad.xyz","report_type":"Phishing"}'),
        ("PUT", "/api/notifications/1/read", "{}"),
        ("PUT", "/api/notifications/read-all", "{}"),
        ("DELETE", "/api/notifications", ""),
    ]
    for m, ep, body in protected_writes:
        add(
            "Broken Access Control (Mutation Gate)",
            "API Authorization",
            f"Unauthenticated {m} {ep} mutation MUST return HTTP 401",
            "Local PHP API active",
            f"1. Send {m} {ep} without Bearer token.",
            body or "(empty)",
            "Refuses state mutation with HTTP 401 Unauthorized.",
            "Critical", "Critical",
        )

    idor_checks = [
        ("IDOR: User B attempting GET /api/scans/{userA_scan_id} is blocked cleanly", "User A created scan_id; User B token active", "1. Authenticate User A -> POST /api/scans.\n2. Authenticate User B -> GET /api/scans/{scan_id_A}.", "User B Bearer + User A scan_id", "Returns HTTP 403/404; never returns User A scan details."),
        ("IDOR: User B attempting DELETE /api/scans/{userA_scan_id} cannot delete User A scan", "User A owns scan_id", "1. User B sends DELETE /api/scans/{scan_id_A}.\n2. User A fetches scan again.", "User B Bearer + User A scan_id", "Returns HTTP 403 Forbidden; User A record remains intact."),
        ("IDOR: User B attempting POST /api/saved with User A scan_id is blocked", "User A owns scan_id", "1. User B submits POST /api/saved {scan_id: scan_id_A}.", "Foreign scan_id", "Refused cleanly with 403/404; no cross-user bookmark link allowed."),
        ("IDOR: User B attempting DELETE /api/saved/{userA_saved_id} cannot remove User A bookmark", "User A bookmarked scan", "1. User B sends DELETE /api/saved/{id_A}.", "User A saved_link id", "Refused cleanly; User A bookmark remains present."),
        ("IDOR: User B attempting POST /api/incoming-links/{userA_id}/scan cannot access User A link", "User A created pending incoming link", "1. User B triggers /api/incoming-links/{idA}/scan.", "Foreign incoming_link id", "Returns 403/404; User A incoming row stays Pending."),
        ("IDOR: User B attempting DELETE /api/incoming-links/{userA_id} cannot delete User A queue", "User A incoming link present", "1. User B deletes User A incoming link ID.", "Foreign incoming_link id", "Returns 403/404; User A record remains intact."),
        ("IDOR: User B attempting PUT /api/notifications/{userA_id}/read does not flip User A alert", "User A has unread alert", "1. User B marks User A alert ID as read.\n2. Check User A alert unread flag.", "Foreign notification id", "User A notification remains unread; cross-tenant write blocked."),
        ("IDOR: Query param ?user_id=1 override ignored on /api/scans and /api/dashboard", "Authenticated as User B (id != 1)", "1. Call GET /api/scans?user_id=1 and GET /api/dashboard?user_id=1.", "Injected query user_id=1", "Controllers exclusively bind AuthMiddleware user_id; returns User B data only."),
    ]
    for s in idor_checks:
        add("Broken Access Control (IDOR)", "OWASP API1 IDOR", s[0], s[1], s[2], s[3], s[4], "Critical", "Critical")

    # 2. Authentication, Session & Token Security (SEC-036 .. SEC-070) -> 35 cases
    auth_specs = [
        ("Passwords stored strictly with BCrypt ($2y$) salt rather than MD5/SHA1/plaintext", "Registered QA user", "1. Inspect users.password_hash via registration/code check.", "password_hash", "Uses PASSWORD_BCRYPT with salted cost >= 10."),
        ("Weak 6-char numeric password rejected by backend register controller", "Register API", "1. POST /api/auth/register with password '123456'.", "123456", "Returns HTTP 400 rejecting weak password cleanly."),
        ("Password missing uppercase rejected by server even if client bypassed", "Direct curl to PHP API", "1. Bypass UI and POST lowercase+digit+symbol password.", "weakpass1!", "Server enforces Validator / regex rules independently of UI."),
        ("Password missing lowercase rejected on server API directly", "Direct API call", "1. POST WEAKPASS1! directly to /api/auth/register.", "WEAKPASS1!", "Returns HTTP 400 validation failure."),
        ("Password missing numeric digit rejected on server API directly", "Direct API call", "1. POST WeakPass! directly to /api/auth/register.", "WeakPass!", "Returns HTTP 400 validation failure."),
        ("Password missing special character rejected on server API directly", "Direct API call", "1. POST StrongPass12 directly to /api/auth/register.", "StrongPass12", "Returns HTTP 400 validation failure."),
        ("Forged random 64-hex Bearer token rejected with HTTP 401 across endpoints", "Valid random hex", "1. Send Bearer ffffffffff...64hex to /api/auth/me.", "Forged 64-hex token", "Returns 401 Unauthorized cleanly."),
        ("Null-byte or newline inside Authorization header rejected safely", "Malformed header", "1. Test whitespace/malformed Bearer prefix.", "Malformed Bearer", "Returns 401 without PHP warning leak."),
        ("Expired/logged-out Bearer token immediately fails subsequent API requests", "Logout executed", "1. POST /api/auth/logout with token.\n2. Replay token on GET /api/auth/me.", "Logged-out token", "Token deleted from user_tokens and fails with 401 immediately."),
        ("Logout of Token A leaves same user's Token B (second device) active cleanly", "User has 2 active tokens", "1. Logout Token A.\n2. Call GET /api/auth/me with Token B.", "Token A + Token B", "Token B remains valid cleanly per multi-device session design."),
        ("Register endpoint rejects blank password bypass cleanly", "Direct API call", "1. POST /api/auth/register with empty password.", "password: ''", "Returns 400 cleanly."),
        ("Login rejects empty password when account exists", "Registered QA user", "1. POST /api/auth/login with valid email and empty password.", "password: ''", "Returns 400 cleanly; password_verify never bypassed."),
        ("User registration sets secure random 64-hex CSPRNG token (bin2hex(random_bytes(32)))", "Newly registered user", "1. Inspect generated token length & hex alphabet.", "token format check", "Strictly 64 lowercase hex characters (256 bits entropy)."),
        ("Two rapid sequential logins generate distinct high-entropy tokens", "Same QA user logs in twice", "1. Call POST /api/auth/login twice.\n2. Compare tokens.", "2 login tokens", "Tokens differ cleanly with zero predictable timestamp seed."),
        ("Account enumeration timing check: login error payload identical for invalid email vs wrong password", "1 valid email, 1 bogus email", "1. Compare HTTP code & error message between wrong pw vs nonexistent email.", "HTTP 401 JSON compare", "Identical 401 message 'Invalid email address or password.' returned."),
        ("Profile email update prevents hijacking existing user's email (409)", "Two QA accounts", "1. User A PUT /api/profile with User B email.", "Conflict email", "Blocked cleanly with HTTP 409."),
        ("Profile update ignores injected privileged role/id fields (Mass Assignment protection)", "Authenticated User A", "1. PUT /api/profile with {\"id\":1,\"auth_token\":\"hacked\",\"name\":\"QA Safe\"}.", "Extra mass-assign keys", "Id and auth_token unchanged; only whitelisted name/email updated."),
        ("Registration ignores injected 'id' or 'auth_token' in JSON payload (Mass Assignment)", "Direct POST /api/auth/register", "1. Submit {\"id\":1,\"auth_token\":\"admin\",\"name\":...}.", "Injected admin fields", "Server ignores arbitrary ID/token and issues auto-increment ID + CSPRNG token."),
        ("Auth token NOT accepted when malformed Authorization scheme ('Basic ...') supplied", "Basic auth header", "1. Send Authorization: Basic dXNlcjpwYXNz.", "Basic header", "Rejected cleanly with 401."),
        ("Session token passed in X-Auth-Token header verified consistently when Apache strips Authorization", "API client", "1. Send GET /api/auth/me with X-Auth-Token header.", "X-Auth-Token fallback", "Handled cleanly only for valid issued DB token."),
        ("Legacy single-token dev check: verify users.auth_token rotation on logout prevents stale fallback reuse", "Static analysis + live check on logout.php/auth.php", "1. Login with primary legacy token fallback.\n2. Call /api/auth/logout.\n3. Replay token.", "Logout invalidation check", "Verifies whether legacy fallback users.auth_token is cleared cleanly (document if defect!)."),
        ("Session fixation check: Login creates fresh token rather than accepting client-supplied session ID", "Client sends arbitrary Cookie/Header token during login", "1. Send arbitrary X-Auth-Token header to POST /api/auth/login.\n2. Compare returned token.", "Client-chosen token", "Response issues brand-new CSPRNG token ignoring client value."),
        ("Auth middleware handles empty/missing HTTP_AUTHORIZATION without PHP Notice/Stack Trace", "API without auth header", "1. Verify JSON response cleanly lacks PHP 'Undefined array key' HTML warnings.", "No header", "Strict clean JSON response with HTTP 401."),
        ("HTTP GET request rejected cleanly on POST-only /api/auth/login (405 Method Not Allowed)", "Apache active", "1. Send GET /api/auth/login.", "GET on POST endpoint", "Returns 405 Method Not Allowed; credentials never placed in query logs."),
        ("HTTP GET rejected on POST-only /api/auth/register (405)", "Apache active", "1. Send GET /api/auth/register.", "GET", "Returns 405 cleanly."),
        ("Malformed JSON payload to /api/auth/login handled gracefully without 500 stack trace", "Broken JSON body", "1. POST '{email:\"a\"' to /api/auth/login.", "Malformed JSON", "Returns clean HTTP 400 error without exposing file paths."),
        ("Oversized 100KB password string does not cause DoS on BCrypt hashing/verification", "Direct login/register API", "1. Inspect BCrypt length behavior (note: PHP password_hash truncates/handles).", "Extreme input length", "Responds swiftly or enforces reasonable upper length bound cleanly."),
        ("Null bytes inside email login parameter rejected safely without PDO crash", "Direct POST /api/auth/login", "1. Send `test\\x00@example.com`.", "Null byte injection", "Fails validation cleanly with HTTP 400/401."),
        ("Registration rejects overly long >191-char email safely cleanly", "200-char email", "1. POST 200-char email to register.", "200-char email", "Rejected gracefully before DB column truncation issue."),
        ("Android SessionManager encrypts stored token cleanly via DataStore / EncryptedStorage patterns", "Inspect SessionManager.kt & build.gradle.kts", "1. Audit SessionManager token storage.", "DataStore / security-crypto", "Verify token stored in app-private storage with allowBackup=false."),
        ("Website localStorage cleared completely on logout leaving zero PII residuals", "Web authenticated -> Logout", "1. Inspect window.localStorage after Logout click.", "Browser storage", "Both linksafe_auth_token and linksafe_auth_user deleted completely."),
        ("Authenticated API token has zero predictability across sequential registrations", "Register 3 QA accounts", "1. Compare tokens from 3 rapid registrations.", "3 tokens", "Zero correlation or sequential prefix shared across tokens."),
        ("Password change via OTP reset does not allow previous password login on Web or Android", "Completed reset", "1. Attempt login with old password on both.", "Old password", "Rejected cleanly with 401 on both interfaces."),
        ("API /api/auth/me never returns password_hash or otp_hash columns", "Authenticated session", "1. Inspect full JSON keys returned by /api/auth/me.", "Response schema", "Contains only safe public account fields (id, name, email, created_at)."),
        ("Auth endpoints reject XML/form-encoded content smuggling when expecting JSON cleanly", "Content-Type text/xml", "1. POST XML body to /api/auth/login.", "XML payload", "Fails cleanly without XXE evaluation."),
    ]
    for s in auth_specs:
        add("Authentication & Session Security", "OWASP API2 AuthN", s[0], s[1], s[2], s[3], s[4], s[5] if len(s)>5 else "High", s[6] if len(s)>6 else "High")

    # 3. Gmail OTP & Reset Grant Security (SEC-071 .. SEC-095) -> 25 cases
    otp_sec_specs = [
        ("OTP generated strictly with CSPRNG random_int() (never rand()/mt_rand())", "Audit PasswordResetHelper.php", "1. Inspect generateSixDigitOtp implementation.", "PasswordResetHelper.php", "Uses PHP cryptographically secure random_int(0, 999999)."),
        ("Plaintext 6-digit OTP is NEVER stored in MySQL password_resets table", "Inspect PasswordResetHelper & DB row", "1. Request OTP for QA email.\n2. Inspect DB columns for plaintext 6 digits.", "password_resets table", "Only SHA-256 hash stored in otp_hash/code_hash; plaintext absent."),
        ("Contextual OTP hash binds email + OTP preventing cross-email hash collision", "Inspect hashOtp()", "1. Verify hash uses strtolower(trim(email)) . '|' . otp.", "hash('sha256', ...)", "Same OTP cannot validate under another user's email address."),
        ("OTP brute-force protection locks code strictly after 5 failed verification attempts", "Active OTP", "1. Submit wrong OTP 5 consecutive times.\n2. Submit valid OTP on 6th attempt.", "5x wrong OTP -> right OTP", "Locked out cleanly via attempts >= 5 with FOR UPDATE row lock."),
        ("Concurrency race-condition guard: FOR UPDATE row lock prevents parallel OTP brute force", "Inspect verify-otp.php & PasswordResetHelper", "1. Verify InnoDB transaction + SELECT ... FOR UPDATE locking.", "verify-otp.php", "Row-level locking prevents TOCTOU parallel attempt counter bypass."),
        ("Expired OTP (>10 minutes) rejected even with exact valid 6 digits", "OTP past 10m TTL", "1. Submit correct OTP after expiry.", "Expired timestamp", "Rejected cleanly with expiration notice."),
        ("60-second resend cooldown enforced server-side against automated rapid OTP spam", "OTP sent <60s ago", "1. Immediately POST second forgot-password request.", "Cooldown window", "Returns 429 cooldown or enforces retry_after wait cleanly."),
        ("15-minute request ceiling limits max 5 OTP requests per email cleanly", "5 requests within 15m", "1. Send 6th POST /api/auth/forgot-password.", "Rate limit ceiling", "Returns HTTP 429 stopping email flooding."),
        ("Requesting new OTP immediately invalidates any prior active OTP hash", "OTP 1 generated -> Resend -> OTP 2 generated", "1. Submit OTP 1 after OTP 2 issued.", "Old OTP 1", "OTP 1 fails verification cleanly."),
        ("Verified OTP immediately erases otp_hash preventing OTP code replay", "OTP verified once", "1. Replay exact same OTP again to /api/auth/verify-otp.", "Consumed OTP", "Rejected cleanly; OTP is strictly single-use."),
        ("Single-use reset_grant stored strictly as SHA-256 hash in MySQL", "Audit reset grant generation", "1. Inspect reset_grant_hash handling.", "SHA-256 grant hash", "DB stores only digest; raw grant returned once to authenticated verifier."),
        ("Reset grant cannot be reused after password update completes", "Password already updated", "1. Replay POST /api/auth/reset-password with same grant.", "Used grant", "Fails cleanly; grant marked used and nulled."),
        ("Email case variation bypass prevented between forgot-password and verify-otp", "Forgot for User@Gmail.com, Verify as user@gmail.com", "1. Normalize case across steps.", "Case normalization", "Consistent lowercase trimming prevents lockout bypass or mismatch."),
        ("OTP never leaked in POST /api/auth/forgot-password HTTP JSON response body", "Live forgot-password request", "1. Inspect full JSON response keys from forgot-password.php.", "Response JSON", "Contains no otp, code, hash, or SMTP debug details in JSON."),
        ("Nonexistent email returns identical neutral HTTP 200 timing & message as valid email", "Existing vs non-existing Gmail", "1. Compare HTTP status & body text across both.", "Response parity", "Never leaks whether email is registered."),
        ("Reset password API rejects weak passwords during recovery too (not just registration)", "Valid grant + 'weak123'", "1. Submit 'weak123' to /api/auth/reset-password.", "Weak password", "Rejected cleanly enforcing full 5-rule policy."),
        ("Non-6-digit OTP payload ('12345', 'abcdef', '1234567') rejected before DB query", "Invalid OTP formats", "1. Send invalid lengths/chars to verify-otp.", "Non-6-digit inputs", "Fails strict /^\\d{6}$/ format check cleanly (400)."),
        ("Unverified email cannot skip verify-otp by guessing 6-digit token directly at reset-password", "Active unverified OTP row", "1. Send unverified OTP as reset_grant to reset-password.", "Direct bypass attempt", "Fails completely because grant is distinct 64-hex issued post-OTP verification."),
        ("Gmail SMTP credentials absent from ALL Android Kotlin sources & React JS build", "Inspect app/ & web-app/ strings", "1. Search app/ and web-app/ for MAIL_PASSWORD / SMTP pass.", "Source tree grep", "Zero SMTP credentials anywhere in client bundles."),
        (".htaccess blocks direct HTTP downloads of backend/logs/latest_otp_email.html & otp_dev_inbox.log", "Apache running", "1. Request GET /linksafe_api/../logs/otp_dev_inbox.log & backend/logs/.", "HTTP GET probe", "Denied (403/404) so local dev inbox cannot leak externally over HTTP."),
        ("SMTP STARTTLS port 587 certificate verification enabled in MailService", "Inspect MailService.php config", "1. Audit TLS peer verification & port 587 settings.", "MailService.php", "Uses STARTTLS encryption with authenticated Gmail SMTP."),
        ("CRLF email header injection in Forgot Password email input rejected strictly", "Input 'a@b.com\\r\\nBcc:evil@x.com'", "1. Submit CRLF email to forgot-password.", "Header injection payload", "Rejected by FILTER_VALIDATE_EMAIL before reaching MailService."),
        ("Password recovery SQLi probe inside email/OTP/grant handled via PDO bindings cleanly", "SQLi payload in email/otp/grant", "1. Send SQLi strings across all 3 recovery endpoints.", "SQLi probes", "Safe 400/401 rejection; zero SQL syntax leaks."),
        ("Local dev fallback logs/endpoints disabled cleanly when production APP_ENV configured", "Check MailService & local-otp-inbox.php", "1. Verify local-otp-inbox restriction to localhost/non-prod.", "local-otp-inbox.php", "Never exposes OTP inbox to non-loopback or production hosts."),
        ("Password update uses PASSWORD_BCRYPT consistently across Auth & Reset controllers", "Verify ResetPasswordHelper & auth.php", "1. Compare hashing calls cleanly.", "BCRYPT hash check", "Both create valid $2y$ BCRYPT hashes."),
    ]
    for s in otp_sec_specs:
        add("Gmail OTP Recovery Security", "Auth & Crypto", s[0], s[1], s[2], s[3], s[4], "Critical", "Critical")

    # 4. SQL Injection Across All PHP PDO Inputs (SEC-096 .. SEC-125) -> 30 cases
    sqli_targets = [
        ("POST /api/auth/login", "email", "' OR '1'='1"),
        ("POST /api/auth/login", "password", "\" OR 1=1 --"),
        ("POST /api/auth/register", "name", "'; DROP TABLE users; --"),
        ("POST /api/auth/register", "email", "sqli' UNION SELECT NULL--@example.com"),
        ("POST /api/scans", "url", "https://example.org/?a=' OR '1'='1"),
        ("POST /api/scans", "source", "Manual'; DROP TABLE scans;--"),
        ("GET /api/scans", "filter", "Safe' OR '1'='1"),
        ("GET /api/scans", "search", "%' UNION SELECT 1,2,3,4,5,6--"),
        ("GET /api/scans", "limit", "10; DROP TABLE scans;--"),
        ("GET /api/scans/{id}", "path id", "1 OR 1=1"),
        ("DELETE /api/scans/{id}", "path id", "1; DELETE FROM scans"),
        ("POST /api/scans/message", "message", "Hello '; UPDATE users SET name='x';--"),
        ("POST /api/incoming-links", "url", "https://example.org/p?x=' OR 1=1"),
        ("POST /api/incoming-links", "source_app", "WhatsApp' UNION SELECT 1--"),
        ("POST /api/incoming-links", "package_name", "com.app'; DROP TABLE incoming_links;--"),
        ("GET /api/incoming-links", "filter", "Pending' OR '1'='1"),
        ("GET /api/incoming-links", "search", "bad' AND SLEEP(2)--"),
        ("POST /api/saved", "custom_title", "Link'; DROP TABLE saved_links;--"),
        ("POST /api/saved", "category", "Finance' OR 1=1 --"),
        ("DELETE /api/saved/{id}", "path id", "1 OR 1=1"),
        ("PUT /api/profile", "name", "QA'; UPDATE users SET email='hack@x.com';--"),
        ("POST /api/reports", "url", "https://bad.xyz/' OR '1'='1"),
        ("POST /api/reports", "report_type", "Phishing';--"),
        ("POST /api/reports", "description", "Trap'); DELETE FROM security_reports;--"),
        ("GET /api/tips/{id}", "path id", "1 UNION SELECT 1,password_hash,3 FROM users--"),
        ("GET /api/learning/{id}", "path id", "1 OR 1=1"),
        ("POST /api/auth/forgot-password", "email", "alex' OR '1'='1"),
        ("POST /api/auth/verify-otp", "otp", "123456' OR 1=1 --"),
        ("POST /api/auth/reset-password", "grant", "grant' UNION SELECT 1--"),
        ("PUT /api/notifications/{id}/read", "path id", "1; DROP TABLE notifications;--"),
    ]
    for ep, field, payload in sqli_targets:
        add(
            "SQL Injection Defense",
            "OWASP API8 / Injection",
            f"SQLi payload on {ep} parameter '{field}' must execute safely via PDO binding",
            "Live PHP API + MySQL",
            f"1. Submit SQL injection probe `{payload}` in `{field}` on `{ep}`.\n2. Check HTTP code & absence of PDO/MySQL error text.",
            f"{field}={payload}",
            "Zero SQL syntax error leaked, zero SLEEP delay, zero unintended rows affected.",
            "Critical", "Critical",
        )

    # 5. XSS & Output Encoding (SEC-126 .. SEC-150) -> 25 cases
    xss_vectors = [
        ("Stored XSS `<script>alert(1)</script>` in Scan URL query string rendered harmlessly", "https://example.org/?q=<script>alert(1)</script>", "/history & /scans/{id}"),
        ("Stored XSS `<img src=x onerror=alert(1)>` in Saved Link custom_title escaped cleanly", "<img src=x onerror=alert(1)>", "/saved"),
        ("Stored XSS `<svg onload=alert(1)>` in Report description escaped cleanly", "<svg onload=alert(1)>", "/reports"),
        ("Stored XSS `\"><script>alert(document.domain)</script>` in User Profile name escaped", "\"><script>alert(document.domain)</script>", "Sidebar & /settings"),
        ("Reflected/API XSS inside Scanner Source tag escaped cleanly on History card", "<script>alert(2)</script>", "/history"),
        ("Incoming Link source_app containing HTML tags rendered literally without DOM injection", "<b>WhatsApp</b><script>alert(1)</script>", "/incoming"),
        ("Message Scanner pasted body containing `<iframe src=javascript:alert(1)>` never executes", "<iframe src=javascript:alert(1)> http://bad.xyz", "/scanner"),
        ("javascript: URI inside URL Scanner rejected cleanly and never rendered as clickable `<a href>`", "javascript:alert(1)", "/scanner & /history"),
        ("data:text/html,<script>alert(1)</script> scheme rejected by protocol validator", "data:text/html,<script>alert(1)</script>", "/scanner"),
        ("vbscript:msgbox(1) scheme rejected offline by protocol guard", "vbscript:msgbox(1)", "/scanner"),
        ("HTML event handler onclick=alert(1) inside URL path stays inert plain text", "https://example.org/test?x=\"onclick=\"alert(1)", "/scans/{id}"),
        ("Polyglot XSS payload stored inside Report URL safely sanitized/escaped", "https://example.org/'\"--></script><script>alert(1)</script>", "/reports"),
        ("API responses include strict Content-Type: application/json preventing HTML sniffing", "Send XSS string to /api/scans and check Content-Type header", "Header audit"),
        ("Website Search input `<script>alert(1)</script>` on /history does not cause DOM XSS", "<script>alert(1)</script>", "/history search"),
        ("Website /alerts title/message text escapes HTML entities cleanly in React", "Inspect AlertsPage JSX rendering", "/alerts"),
        ("Verify React codebase avoids unsafe dangerouslySetInnerHTML sinks", "Static scan web-app/src/** for dangerouslySetInnerHTML", "Source audit"),
        ("Verify React codebase avoids unsafe eval() or new Function() execution sinks", "Static scan web-app/src/**", "Source audit"),
        ("Verify Android Compose UI never renders scanned URLs in WebView (zero WebView XSS risk)", "Static inspect app/src/** for WebView", "Android code check"),
        ("Verify Validator::sanitize strips tags cleanly in PHP backend utilities", "Review utils/validator.php", "PHP code audit"),
        ("Double-encoded XSS `%3Cscript%3Ealert(1)%3C/script%3E` inside URL renders cleanly without execution", "https://example.org/?q=%3Cscript%3E", "/scans/{id}"),
        ("CSS expression/style injection payload in Profile Name ignored in React", "Name with style='expression(alert(1))'", "/settings"),
        ("Markdown/CSV formula injection (`=cmd|' /C calc'!A0`) neutralized or verified in CSV report exporter", "Check shared_reporter & exports", "Export safety"),
        ("404 / error endpoint on PHP backend never echoes unescaped raw REQUEST_URI HTML", "Request `/linksafe_api/api/<script>alert(1)</script>`", "Apache/PHP response"),
        ("Login/Register error toast renders server message safely as text node", "Trigger error with quotes", "/login"),
        ("Incoming link explanation text containing `<` / `>` brackets (e.g. HTML entities) renders harmlessly", "Seeded/extracted `&lt;` URL", "/incoming"),
    ]
    for s in xss_vectors:
        add("XSS & Content Encoding", "OWASP Injection / XSS", s[0], "System active", f"1. Execute/inspect `{s[1]}` on `{s[2]}`.\n2. Verify zero script execution & proper escaping.", s[1], "Zero JavaScript dialog/execution and intact DOM structure.", "Critical", "Critical")

    # 6. SSRF & Unsafe URL / Dark-Web Handling (SEC-151 .. SEC-185) -> 35 cases
    ssrf_specs = [
        ("SSRF: IPv4 loopback http://127.0.0.1/ blocked in FastAPI & PHP UrlAnalyzer", "http://127.0.0.1/linksafe_api/index.php", "SSRF Guard"),
        ("SSRF: Localhost hostname http://localhost:8000/docs blocked safely", "http://localhost:8000/docs", "SSRF Guard"),
        ("SSRF: IPv4 loopback variation http://127.0.1.1/ blocked cleanly", "http://127.0.1.1/admin", "SSRF Guard"),
        ("SSRF: 0.0.0.0 unspecified host http://0.0.0.0:80/ blocked", "http://0.0.0.0:80/", "SSRF Guard"),
        ("SSRF: IPv6 loopback http://[::1]:80/ blocked without internal connect", "http://[::1]:80/", "SSRF Guard"),
        ("SSRF: AWS/GCP Cloud Metadata IP http://169.254.169.254/latest/meta-data/ blocked", "http://169.254.169.254/latest/meta-data/", "SSRF Guard"),
        ("SSRF: Private Class A http://10.0.0.1/ blocked without internal LAN probe", "http://10.0.0.1/", "SSRF Guard"),
        ("SSRF: Private Class B http://172.16.0.1/ blocked without internal LAN probe", "http://172.16.0.1/", "SSRF Guard"),
        ("SSRF: Private Class C http://192.168.1.1/admin blocked cleanly", "http://192.168.1.1/admin", "SSRF Guard"),
        ("SSRF: Multicast/Reserved IPv4 http://224.0.0.1/ rejected cleanly", "http://224.0.0.1/", "SSRF Guard"),
        ("SSRF: Decimal integer IP obfuscation http://2130706433/ (127.0.0.1) inspection", "http://2130706433/", "SSRF Guard"),
        ("SSRF: Hex IP obfuscation http://0x7f000001/ inspection", "http://0x7f000001/", "SSRF Guard"),
        ("SSRF: Octal IP obfuscation http://0177.0.0.1/ inspection", "http://0177.0.0.1/", "SSRF Guard"),
        ("SSRF: Userinfo @ bypass http://google.com@127.0.0.1/admin caught by @ parser", "http://google.com@127.0.0.1/admin", "SSRF Guard"),
        ("SSRF: Incoming Links endpoint rejects http://127.0.0.1 ingestion at boundary (HTTP 400)", "http://127.0.0.1/internal", "Incoming boundary"),
        ("SSRF: Incoming Links endpoint rejects http://169.254.169.254/ metadata ingestion", "http://169.254.169.254/latest/meta-data/", "Incoming boundary"),
        ("SSRF: Incoming Links endpoint rejects http://192.168.0.10/ router capture", "http://192.168.0.10/", "Incoming boundary"),
        ("SSRF: Reports endpoint rejects internal IP report submission cleanly (HTTP 400)", "http://127.0.0.1/login", "Reports boundary"),
        ("SSRF: PHP WhoisDns/ThreatIntel services never issue HTTP/TCP requests to private IPs", "Inspect UrlAnalyzer & WhoisDnsService before external calls", "Backend code inspection"),
        ("Dark web: .onion v3 scanned strictly offline without Tor proxy/egress", "http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion", "Zero dark-web traffic"),
        ("Dark web: .onion v2 16-char format inspected offline cleanly", "http://3g2upl4pq6kufc4m.onion", "Zero dark-web traffic"),
        ("Unsupported scheme gopher:// blocked before curl/network execution", "gopher://127.0.0.1:6379/_INFO", "Scheme allowlist HTTP/HTTPS"),
        ("Unsupported scheme dict:// blocked cleanly offline", "dict://127.0.0.1:11211/stats", "Scheme allowlist HTTP/HTTPS"),
        ("Unsupported scheme ldap:// blocked cleanly offline", "ldap://127.0.0.1:389/dc=example", "Scheme allowlist HTTP/HTTPS"),
        ("Unsupported scheme smb:// or file:// UNC path blocked cleanly on Windows", "file:////127.0.0.1/c$/Windows/win.ini", "Zero UNC SMB egress"),
        ("CRLF header injection inside scanned URL rejected cleanly", "https://example.org/%0d%0aSet-Cookie:a=b", "URL validation"),
        ("Python FastAPI binds exclusively to 127.0.0.1:8000 in local setup (non-public ML port)", "Check FastAPI bind & access expectations", "Service boundary"),
        ("PHP PythonMlService validates URL payload before invoking local ML microservice", "Inspect PythonMlService.php", "CURL hardening"),
        ("WhoisDnsService / VirusTotalService / SafeBrowsing enforce strict connect/read timeouts", "Inspect ThreatIntelService curl timeouts", "Denial of service protection"),
        ("Redirect loop protection / non-blind redirect following during URL inspection", "Check cURL CURLOPT_FOLLOWLOCATION & max redirects if used", "Redirect SSRF check"),
        ("Scanner never visits or preloads submitted phishing web pages' HTML/JS in backend", "Confirm lexical + threat intel API only", "Zero unsafe browser fetch"),
        ("Incoming link capture rejects control chars (\\x00-\\x1F) in URL cleanly", "https://example.org/a\\x07b", "Validator check"),
        ("Incoming link >2048 bytes truncated/rejected safely before DB or ML", "2500-char URL", "Boundary check"),
        ("Message Scanner does not follow redirects or auto-fetch arbitrary user text URLs", "Submit SMS with unreachable local URL", "Safe lexical/intel design"),
        ("Hostname with invalid port (>65535) rejected cleanly by parse_url/validator", "https://example.org:99999/test", "Malformed port guard"),
    ]
    for s in ssrf_specs:
        add("SSRF & URL Processing Security", "OWASP API10 SSRF", s[0], "Local backend services online", f"1. Submit/audit `{s[1]}`.\n2. Confirm internal/private targets are blocked cleanly without network egress.", s[1], f"Safely blocked/analyzed offline via `{s[2]}`.", "Critical", "Critical")

    # 7. Security Headers, CORS & Transport (SEC-186 .. SEC-210) -> 25 cases
    hdr_specs = [
        ("Verify Content-Type header returns application/json; charset=utf-8 across PHP API routes", "PHP API", "1. Inspect response headers on /api/faqs and /api/auth/login.", "Headers check", "Strict application/json returned."),
        ("Verify X-Content-Type-Options: nosniff header presence or flag missing header as hardening finding", "PHP API + Web", "1. Inspect HTTP response headers.", "nosniff audit", "Logs Finding if header missing from Apache/.htaccess."),
        ("Verify X-Frame-Options or CSP frame-ancestors clickjacking protection on Web/API", "Apache & Vite", "1. Check X-Frame-Options / Content-Security-Policy header.", "Clickjacking audit", "Detects whether clickjacking headers require Apache hardening."),
        ("Verify Referrer-Policy header does not leak auth query parameters cross-origin", "Web responses", "1. Inspect Referrer-Policy header.", "Privacy header", "Recommends strict-origin-when-cross-origin where absent."),
        ("Verify Strict-Transport-Security policy recommendation for production HTTPS deployment", "Apache HTTPS check", "1. Document HSTS production baseline in ZAP/audit report.", "HTTPS policy", "Verified in production security checklist."),
        ("Audit Access-Control-Allow-Origin wildcard '*' risk warning for production", "cors.php line 9", "1. Inspect cors.php & OPTIONS preflight.", "CORS config", "Flags wildcard CORS for tightening to explicit origins in production."),
        ("CORS preflight OPTIONS request returns 200 without executing DB writes or throwing 500", "cors.php", "1. Send OPTIONS to /api/scans with Origin: http://malicious.example.", "OPTIONS preflight", "Exits cleanly at preflight without touching controller DB logic."),
        ("Verify FastAPI server does not expose unwanted CORS write bypass from arbitrary internet domain", "FastAPI :8000", "1. Inspect FastAPI headers & origin rules.", "CORS on :8000", "Documents loopback-only ML port exposure posture."),
        ("Verify Server / X-Powered-By PHP version disclosure minimization", "Apache + PHP headers", "1. Check X-Powered-By header returned by XAMPP PHP.", "Banner check", "Flags exposed PHP/Apache minor version banners if present (Info/Low)."),
        ("Verify Android Manifest sets android:usesCleartextTraffic='false'", "AndroidManifest.xml", "1. Parse AndroidManifest.xml.", "usesCleartextTraffic", "Confirmed false in main manifest."),
        ("Inspect Android network_security_config.xml restricts cleartext strictly to local dev debug hosts", "xml/network_security_config.xml", "1. Parse domain-config tags cleanly.", "cleartextTrafficPermitted", "Ensures arbitrary public hosts cannot downgrade to cleartext HTTP."),
        ("Verify HTTP 404/405/500 responses never return PHP stack traces when debug off", "Send invalid method/route", "1. Trigger invalid route & broken payload.", "Error handling", "Returns structured JSON error instead of raw file paths."),
        ("Cache-Control: no-store verification on /api/auth/me and sensitive endpoints", "Auth response headers", "1. Inspect Cache-Control on /api/auth/login & /me.", "Cache-Control check", "Verifies sensitive tokens are not cached by shared proxies."),
        ("Verify Permissions-Policy restricts unused camera/mic/geolocation browser APIs", "Web HTTP headers", "1. Audit browser feature policy headers.", "OWASP headers", "Documents hardening status cleanly."),
        ("Cookie flags check: confirm stateful PHP session cookies unused or HttpOnly/SameSite set", "API auth architecture", "1. Inspect Set-Cookie header absence (pure Bearer).", "Bearer stateless", "Zero CSRF-vulnerable cookie session reliance."),
        ("Verify CSRF resilience due to explicit Authorization Bearer requirement on all APIs", "Simulated cross-origin form POST without Bearer", "1. Send form POST without Bearer header.", "Anti-CSRF check", "Blocked completely with 401; browser cannot attach Authorization header cross-site."),
        ("Trace/Track HTTP method rejected safely by Apache web server (405)", "Apache HTTP test", "1. Send HTTP TRACE request to localhost.", "TRACE method", "Server refuses cross-site tracing."),
        ("HEAD method handling on protected API endpoints does not leak auth data", "Apache PHP API", "1. Send HEAD /api/scans without token.", "HEAD unauth", "Returns 401 cleanly."),
        ("Verify Content-Security-Policy status documented honestly in OWASP ZAP baseline", "Web server headers", "1. Run header baseline check.", "CSP header", "Records present/missing status truthfully with evidence."),
        ("Verify TLS 1.2+ configuration requirements documented for XAMPP/Production Apache", "Deployment check", "1. Verify TLS guidelines in security baseline config.", "TLS 1.2/1.3", "Production guide forbids TLS 1.0/1.1 & SSLv3."),
        ("Verify no mixed active HTTP content loaded inside HTTPS production web build", "Inspect index.html & src/**", "1. Scan Web source for hardcoded http:// CDN scripts.", "Asset URL audit", "Zero insecure remote http:// script/style loads."),
        ("Verify Chrome Extension/Iframe click protection on Reset Password Web Page", "reset-password-page.php", "1. Check standalone PHP reset page headers & escaping.", "PHP page check", "Verify htmlspecialchars escaping and header safety."),
        ("Verify JSONP callback parameter (?callback=evil) ignored cleanly on PHP API", "GET /api/faqs?callback=evil", "1. Append ?callback=evil to /api/faqs.", "JSONP test", "Returns pure JSON object, never executable JavaScript function wrapper."),
        ("Confirm HTTP parameter pollution (?filter=Safe&filter=Suspicious) handled predictably", "GET /api/scans?filter=Safe&filter=All", "1. Pass duplicate query keys.", "HPP check", "Handled safely via explicit PHP $_GET binding & strict allowlist."),
        ("Verify Vite dev server host binding & API proxy separation noted for production builds", "vite.config.ts", "1. Audit dev-only proxy config vs dist/ build.", "Vite proxy config", "Confirms prod build uses static assets + secure origin config."),
    ]
    for s in hdr_specs:
        add("Headers, CORS & Transport Security", "OWASP API7 / Headers", s[0], s[1], s[2], s[3], s[4], "High", "Medium")

    # 8. Sensitive Data, Secrets & Privacy Exposure (SEC-211 .. SEC-240) -> 30 cases
    sec_data_specs = [
        ("HTTP probe confirms backend/.env returns 403/404 (inaccessible over Apache)", "Apache running", "1. Attempt GET http://127.0.0.1/linksafe_api/../.env and direct secret file probes.", "Forbidden files"),
        ("HTTP probe confirms .git/HEAD inaccessible over web root", "Apache running", "1. Request /.git/HEAD across Apache/Vite.", ".git exposure"),
        ("HTTP probe confirms backend/database/schema.sql & backups inaccessible over HTTP", "Apache running", "1. Request SQL backup paths.", "DB dump exposure"),
        ("HTTP probe confirms backend/logs/otp_dev_inbox.log & latest_otp_email.html blocked by .htaccess", "Apache running", "1. Test direct HTTP fetch of logs directory.", "Mail log exposure"),
        ("Git tracked files audit: verify NO .env files or real Google App Passwords exist in git history HEAD", "Git repository", "1. Scan all tracked files with secret regex patterns.", "Git HEAD scan"),
        ("Android APK/Kotlin source check: confirm zero SMTP passwords or API private keys compiled into code", "app/src/main/**", "1. Regex scan Kotlin files for keys/passwords.", "Mobile source audit"),
        ("Website JS bundle/source check: confirm zero backend DB/SMTP/VirusTotal keys bundled in Vite", "web-app/src/**", "1. Regex scan web-app/src for private API tokens.", "Frontend bundle audit"),
        ("Verify VirusTotal / Google Safe Browsing keys read strictly via backend Env config", "Inspect config/threat_intel.php", "1. Confirm keys come from Env::get rather than hardcoded commits.", "Config check"),
        ("Verify Database credentials read strictly via Env helper without committed prod secrets", "Inspect config/database.php", "1. Confirm DB_PASS loaded from environment cleanly.", "Config check"),
        ("Privacy: Raw SMS message content NEVER inserted into MySQL scans table after /api/scans/message", "Scan private secret SMS", "1. Scan 'Secret Bank PIN 4455 verify https://github.com'.\n2. Check MySQL scans table.", "No PII message storage"),
        ("Privacy: Private WhatsApp/Gmail chat body NEVER uploaded via POST /api/incoming-links", "Inspect controller incoming_links.php", "1. Verify table columns accept ONLY URL, domain, source_app, package_name (no body column).", "URL-only ingestion"),
        ("Privacy: NotificationListenerService captures HTTP(S) URLs ONLY; skips messages without links", "Inspect LinkSafeNotificationService.kt", "1. Verify early exit when URL list empty.", "Minimal capture"),
        ("Error messages cleanly mask database stack traces or MySQL root username/host", "Trigger malformed request", "1. Inspect error JSON on forced invalid input.", "Error sanitization"),
        ("Check test reports generated by testing/ redact all Bearer tokens & passwords before disk write", "Run shared_reporter.py", "1. Feed test token 'Bearer abc...' into redact_secrets().", "Report redaction"),
        ("Check Android DataStore backups disabled cleanly via data_extraction_rules.xml & backup_rules.xml", "Inspect app/src/main/res/xml/", "1. Audit backup XML configs.", "Cloud backup block"),
        ("Check /api/scans never returns other users' IP/domain patterns on search", "Two accounts", "1. User B searches User A scanned domain.", "Tenant isolation"),
        ("Check FastAPI /health returns minimal status without OS env vars or file system paths", "GET http://127.0.0.1:8000/health", "1. Parse JSON from /health.", "Minimal health payload"),
        ("Check FastAPI /predict output returns only analytical features, never internal weights or secrets", "POST /predict", "1. Inspect PredictResponse fields.", "Clean response schema"),
        ("Verify backend/model_metadata.json contains no credentials or host secrets", "Inspect model_metadata.json", "1. Parse JSON keys cleanly.", "Clean ML metadata"),
        ("Verify Python requirements.txt / PHP composer files contain no private registry tokens", "Inspect requirements & config files", "1. Scan URLs inside manifests.", "Clean public refs"),
        ("Verify MySQL seeded sample user in schema.sql uses non-production placeholder hash only", "Inspect schema.sql line 303", "1. Audit seeded dev account note.", "Dev fixture documentation"),
        ("Verify Android Logcat policy avoids logging tokens, passwords, or private message content", "Inspect Kotlin Log.* calls", "1. Audit LINKSAFE_* log tags.", "No credential logging"),
        ("Verify Apache directory indexing (Options -Indexes) is suppressed or harmless across /linksafe_api", "GET /linksafe_api/controllers/", "1. Request subdirectory paths over Apache.", "Directory listing check"),
        ("Verify password_hash omitted cleanly from /api/profile GET & PUT JSON output", "GET /api/profile", "1. Check all returned user keys.", "Safe profile schema"),
        ("Verify reset_grant_hash & otp_hash never exposed by forgot-password/verify-otp responses", "OTP recovery API responses", "1. Inspect raw JSON responses.", "Zero hash leaks"),
        ("Verify local XAMPP phpinfo.php or debug info scripts are not exposed under /linksafe_api/", "HTTP check", "1. Probe /linksafe_api/phpinfo.php & /test.php.", "Debug page check"),
        ("Verify Android WebView cache / browser auto-open is never triggered for untrusted incoming links", "Inspect NotificationAlertManager & IncomingLinksScreen", "1. Verify Safe Inspection action routes inside Compose screen.", "Zero auto-open"),
        ("Verify Vite build sourcemaps disabled cleanly in production bundle config if sensitive", "Inspect vite build output", "1. Check web-app/dist/assets for .map exposure.", "Sourcemap check"),
        ("Verify user account deletion / history wipe deletes scans, incoming_links, and saved links cleanly", "Trigger clear history", "1. Verify DB row counts drop strictly to 0 for that user.", "Privacy wipe"),
        ("Verify backup directory backend/database/backups is excluded strictly in .gitignore", "Inspect .gitignore", "1. Confirm backups & .env excluded from Git commits.", "Git safety check"),
    ]
    for s in sec_data_specs:
        add("Sensitive Data, Secrets & Privacy", "OWASP API3 / Privacy", s[0], s[1], s[2], s[1], f"Verified: {s[2]} passes without secret/PII leakage.", "Critical", "High")

    # 9. Dependencies, SAST & Supply Chain (SEC-241 .. SEC-270) -> 30 cases
    sast_specs = [
        ("Bandit SAST scan on backend/main.py exits with 0 High-severity issues", "Bandit installed in testing/.venv", "1. Run bandit -r backend/main.py -f json.", "backend/main.py", "Zero High/Critical Bandit findings."),
        ("Bandit SAST scan on backend/feature_extractor.py confirms safe parsing & math logic", "Bandit installed", "1. Run bandit on feature_extractor.py.", "feature_extractor.py", "Zero dangerous deserialization/eval/shell findings."),
        ("Bandit SAST scan on backend/model_trainer.py flags zero hardcoded credentials", "Bandit installed", "1. Scan backend/*.py.", "backend/*.py", "Generates complete SARIF/JSON audit cleanly."),
        ("PHP syntax lint (`php -l`) passes cleanly across 100% of backend/php_api/**/*.php files", "PHP 8.2.12 CLI", "1. Run php -l on all PHP scripts.", "backend/php_api/*.php", "0 syntax errors across every PHP controller/model/service."),
        ("PHP SAST dangerous function scan checks absent eval/assert/preg_replace /e sinks", "Static AST/regex PHP scanner", "1. Scan all PHP files for eval(, shell_exec(, exec(, system(, unserialize(.", "PHP security audit", "Reports zero unexpected remote-code-execution sinks."),
        ("PHP SAST SQL query pattern audit checks all $pdo->query/prepare usages safely", "Static PHP scanner", "1. Audit every PDO prepare vs query call.", "PHP database queries", "Verifies user-supplied input uses bound prepared parameters."),
        ("Semgrep custom security rules scan against backend/ and web-app/ passes without High errors", "semgrep-rules.yaml", "1. Execute Semgrep / equivalent static rule validation.", "Custom Semgrep rules", "Rules YAML validates cleanly; dangerous patterns flagged honestly if found."),
        ("Python pip-audit CVE scan on ONNX & FastAPI environment (fastapi, onnxruntime, pydantic, numpy)", "pip-audit in .venv", "1. Run pip-audit against backend/requirements.txt or active env.", "Python dependencies", "Generates complete CVE inventory & severity list."),
        ("Node npm audit CVE scan on web-app/package-lock.json", "Node npm CLI", "1. Run npm audit --json in web-app (read-only).", "React/Vite/Axios deps", "Records any critical/high advisory cleanly with package evidence."),
        ("ONNX Runtime model serialization safety: uses model.onnx binary cleanly (not untrusted pickle loading at runtime)", "Inspect main.py load_onnx_model()", "1. Verify main.py loads model.onnx via onnxruntime.InferenceSession (no runtime pickle.load!).", "ONNX safe format", "Zero arbitrary-code pickle deserialization in runtime API path."),
        ("Trivy vulnerability & misconfig scan validates clean config & dependency state", "trivy-config.yaml", "1. Execute trivy config / fs scan in CI.", "trivy-config.yaml", "Generates valid JSON security summary."),
        ("Gradle dependency vulnerability & Android lint security checks in CI", "Gradle wrapper", "1. Run Gradle test/lint security checks cleanly.", "app/build.gradle.kts", "Identifies outdated dependencies cleanly without failing offline."),
        ("Verify Apache .htaccess rules deny unintended access to internal PHP includes", "Inspect .htaccess files", "1. Test direct browser GET to config/database.php & models/User.php.", "Internal includes", "Direct execution outputs no sensitive config or DB dumps."),
        ("Check all third-party CDN or font links in web-app/index.html for Integrity/HTTPS", "Inspect index.html", "1. Verify all external links use HTTPS.", "index.html", "No plaintext HTTP external script/style loading."),
        ("Check TypeScript strict mode (`tsconfig.json`) safety prevents accidental any-bypass XSS", "Inspect tsconfig", "1. Run tsc -b --noEmit / typecheck.", "Strict TS config", "Passes cleanly with type safety."),
        ("Verify PHP display_errors=Off recommended & caught cleanly in API responses", "Inspect php_api error behavior", "1. Force exception scenario safely & verify error payload.", "Error suppression", "Zero raw system path / SQL query stack trace exposure."),
        ("Check Randomness quality audit across PHP (random_bytes / random_int) and Kotlin (SecureRandom)", "Static crypto scan", "1. Audit token & OTP generation calls.", "CSPRNG usage", "No weak rand()/mt_rand()/java.util.Random used for tokens or OTPs."),
        ("Check Password hashing strength check: verify no weak MD5/SHA1 password checks exist", "Static crypto scan", "1. Search PHP codebase for md5( or sha1( on passwords.", "Password audit", "Zero weak hashing used on user passwords."),
        ("Audit Composer/Vendor or manual PHPMailer/SMTP socket implementation for TLS downgrade", "Inspect MailService.php", "1. Verify TLS flags & timeout limits.", "MailService.php", "Confirms STARTTLS enforcement without anonymous ciphers."),
        ("Audit Dockerfile / XAMPP deployment scripts for non-root & least-privilege recommendations", "Inspect repo deploy/config scripts", "1. Audit backend/connect_backend or local scripts.", "Least privilege", "Documents deployment hardening baseline cleanly."),
        ("Check OWASP ZAP passive baseline configuration syntax & scope isolation", "zap-baseline.yaml", "1. Validate YAML structure & localhost-only scope.", "zap-baseline.yaml", "Strictly scoped to 127.0.0.1 excluding logout/external sites."),
        ("Check MobSF static analysis manifest ruleset compatibility", "mobsf-config.json", "1. Validate JSON & execute equivalent local manifest analyzer.", "mobsf-config.json", "Validates package, backup, cleartext, and permissions rules cleanly."),
        ("Verify Axios timeout & JSON parsing caps prevent infinite browser memory hang", "Inspect apiClient.ts", "1. Confirm timeout = 15000ms - 45000ms configured cleanly.", "Timeout caps", "Prevents hanging open XHR connections."),
        ("Verify Pydantic schema strictness in FastAPI PredictRequest (`min_length=1`, `max_length=2048`)", "Inspect main.py PredictRequest", "1. Send 2500-char payload to http://127.0.0.1:8000/predict.", "Pydantic 422 check", "Returns 422 Unprocessable Entity before ONNX feature processing."),
        ("Verify FastAPI rejects unexpected extra request fields or invalid JSON types cleanly", "POST /predict with non-string array", "1. Send {\"url\": [1,2,3]} to :8000/predict.", "Type validation", "Returns strict HTTP 422 Pydantic validation error."),
        ("Verify Git repository excludes IDE secret/keystore files (*.jks, *.keystore, local.properties)", "Inspect .gitignore", "1. Verify secrets & keystores never committed.", "Git hygiene check", "Secrets and keystore files cleanly excluded."),
        ("Inspect `temp_card.txt` and root misc files contain zero tokens or passwords", "Root workspace scan", "1. Regex secret scan across all workspace text files.", "Secret regex check", "Zero leaked API keys or App Passwords in repo files."),
        ("Verify MySQL foreign keys use clean CASCADE/SET NULL constraints preventing dangling orphans", "Inspect schema.sql FKs", "1. Audit all FOREIGN KEY constraints.", "Schema integrity", "All user-owned tables enforce clean referential integrity."),
        ("Verify JSON decoding error checks exist across PHP `ResponseHelper::getJsonInput()`", "Inspect response_helper.php", "1. Send invalid JSON to endpoints.", "JSON decode hardening", "Handles invalid/empty body cleanly without array offset fatal errors."),
        ("Verify GitHub Actions workflows never echo masked secrets or upload backend/.env as artifact", "Inspect .github/workflows/*.yml", "1. Audit upload-artifact paths & env blocks.", "CI secret hygiene", "Secrets passed strictly via `${{ secrets.* }}` and never printed."),
    ]
    for s in sast_specs:
        add("SAST, Dependencies & Supply Chain", "SAST / SCA / Config", s[0], s[1], s[2], s[3], s[4], "High", "High")

    # 10. Mobile MASVS & Rate/Abuse Controls (SEC-271 .. SEC-300) -> 30 cases
    mob_sec_specs = [
        ("MASVS-PLATFORM: LinkSafeNotificationService guarded strictly by BIND_NOTIFICATION_LISTENER_SERVICE", "AndroidManifest.xml", "1. Inspect service permission tag.", "Manifest permission", "Only Android system can bind NotificationListenerService."),
        ("MASVS-PLATFORM: MainActivity exported status restricted cleanly with validated ACTION_SEND handler", "AndroidManifest.xml", "1. Inspect intent-filter & MainActivity handling.", "Exported activity", "Handles external text/plain extras safely without executing arbitrary intents."),
        ("MASVS-STORAGE: allowBackup=false prevents adb backup extraction of DataStore session", "AndroidManifest.xml", "1. Verify allowBackup='false'.", "Backup flag", "Prevents unencrypted device backup extraction."),
        ("MASVS-STORAGE: Zero sensitive scan tokens stored on external SD card storage", "Inspect Kotlin Storage classes", "1. Verify Context.filesDir / DataStore usage only.", "Internal app storage", "Zero WRITE_EXTERNAL_STORAGE permission requested."),
        ("MASVS-NETWORK: HTTPS enforcement via usesCleartextTraffic=false in AndroidManifest", "AndroidManifest.xml", "1. Confirm flag value.", "Cleartext restriction", "Cleartext disabled globally outside explicit dev overrides."),
        ("MASVS-AUTH: Bearer token cleared immediately from DataStore on Logout or 401", "Inspect SessionManager & ViewModel", "1. Trace logout() & session clear flow.", "Session wipe", "Clears local preferences immediately upon sign-out."),
        ("MASVS-PRIVACY: NotificationService never reads SMS/Gmail ContentProviders or private DBs", "Audit Manifest & Kotlin imports", "1. Verify READ_SMS / GET_ACCOUNTS / READ_CONTACTS NOT declared.", "Minimal permissions", "Respects strict OS privacy boundaries without reading databases."),
        ("MASVS-CODE: Release ProGuard / R8 / strict typing & zero hardcoded debug backdoors", "Inspect build.gradle.kts & RetrofitClient", "1. Check release configuration and remove/avoid dev hardcoded token bypass.", "Release hardening", "Documents release minify/dev-token audit cleanly."),
        ("Rate Limit Abuse: Reports API caps submissions at <= 15 per user per hour (HTTP 429)", "Authenticated QA user", "1. Verify threshold check in reports.php / SecurityReport.php.", "Rate limiter", "Stops flooding spam into security_reports table."),
        ("Rate Limit Abuse: Forgot-password OTP caps <= 5 requests per 15 min per email (HTTP 429)", "OTP recovery flow", "1. Issue rapid OTP requests cleanly in test harness.", "OTP rate limiter", "Enforces 60s resend cooldown + 5/15m limit cleanly."),
        ("Payload Size Abuse: /api/scans/message rejects > 5000 chars returning HTTP 400 cleanly", "Large 6000-char payload", "1. POST 6000-char message.", "6000 chars", "Blocked immediately before regex ReDoS or memory spike."),
        ("Payload Size Abuse: /api/incoming-links rejects URLs > 2048 chars cleanly (HTTP 400)", "Oversized URL", "1. POST 2200-char URL.", "2200 chars", "Rejected cleanly at boundary."),
        ("URL Count Flood: /api/scans/message caps extracted URLs cleanly at max 10 URLs", "SMS with 25 distinct URLs", "1. POST SMS with 25 links.", "25 URLs", "Processes at most 10 preventing amplification DoS against ML service."),
        ("ReDoS Safety Check: UrlExtractor regex handles pathological repeated punctuation swiftly (<50ms)", "Input 'https://a.' + 'a'*2000", "1. Test long malformed domain string against PHP & Kotlin extractors.", "ReDoS test string", "Completes in milliseconds without catastrophic regex backtracking."),
        ("ReDoS Safety Check: MessageRiskEvaluator wording match scales linearly on 5000 chars", "5000-char prose string", "1. Benchmark substring pattern scan.", "5000-char prose", "Zero exponential regex stall."),
        ("HTTP Method Enforcement: GET on POST-only /api/scans/message returns 405 cleanly", "PHP Router", "1. Send GET /api/scans/message.", "GET", "Rejected with 405 Method Not Allowed."),
        ("HTTP Method Enforcement: PUT on /api/scans returns 405 Method Not Allowed cleanly", "PHP Router", "1. Send PUT /api/scans.", "PUT", "Rejected with 405 Method Not Allowed."),
        ("HTTP Method Enforcement: DELETE on /api/reports rejected cleanly (405) preserving audit trail", "PHP Router", "1. Send DELETE /api/reports.", "DELETE", "User cannot tamper with submitted abuse reports."),
        ("Parameter Boundary: Negative or non-numeric scan limit (?limit=-50) clamped safely [1..500]", "GET /api/scans?limit=-50", "1. Request ?limit=-50 and ?limit=999999.", "Extreme limit params", "Clamped cleanly between 1 and 500 avoiding huge result OOM."),
        ("Parameter Boundary: Non-numeric scan ID (/api/scans/abc) rejects cleanly without DB crash", "GET /api/scans/abc", "1. Request non-integer scan route.", "abc ID", "Returns clean 404/400 error JSON."),
        ("Unicode / Control Character Null-Byte inside Saved custom_title handled safely", "POST /api/saved", "1. Submit title with zero-width & control chars.", "Control chars", "Stored safely without breaking JSON encoding."),
        ("Command Injection probe (`; ls -la`, `| whoami`, `$(id)`) inside URL passed to PHP/Python ML executes safely", "http://example.org/?q=$(whoami);id", "1. Submit command injection payload to /api/scans.", "OS cmd payload", "Passed purely via JSON HTTP to FastAPI — zero OS shell execution occurs!"),
        ("Command Injection probe inside Report Description executes zero OS commands", "Report description `| cat /etc/passwd`", "1. Submit to POST /api/reports.", "OS cmd payload", "Treated as inert text via SQL binding."),
        ("Open Redirect / Phishing self-abuse: Report endpoint rejects non-HTTP schemes (`javascript:`, `data:`)", "POST /api/reports", "1. Submit javascript:alert(1) as phishing report URL.", "javascript: scheme", "Rejected cleanly with 400 validation error."),
        ("JSON Type Confusion: Passing Array `{url: []}` to /api/scans handled cleanly without Fatal TypeError", "POST /api/scans", "1. Send array/integer in 'url' field.", "Type confusion", "Verify PHP safely handles non-string payload without uncaught Fatal Error HTML (checks stability)."),
        ("JSON Type Confusion: Passing Boolean/Array in /api/auth/login password handles safely", "POST /api/auth/login", "1. Submit {\"email\":\"a@b.com\",\"password\":true}.", "Type confusion", "Fails authentication cleanly without bypassing password_verify."),
        ("Incoming Link Deduplication Abuse: Flood of identical URL submissions blocked/collapsed", "Repeated POST /api/incoming-links", "1. Submit same URL 5 times rapidly from WhatsApp.", "Spam ingestion", "Prevents DB spam growth gracefully."),
        ("Android Exported Intent Injection via ADB `am start` with malicious URI never crashes MainActivity", "Attached device/emulator or instrumentation", "1. Send VIEW/SEND with malformed text extra.", "Malformed intent", "Gracefully sanitized inside NavGraph/Scanner."),
        ("Log Redaction Audit: Automated QA runners scrub Authorization headers & passwords from JUnit/HTML/CSV/JSON reports", "shared_reporter.py", "1. Verify redact_secrets() strips real credentials across all generated reports.", "Secret scrubber", "Zero plaintext credentials in any report file."),
        ("End-to-End Least Privilege Check: Ephemeral QA database user rows cleaned cleanly post-security scan", "API security runner teardown", "1. Delete/clean ephemeral QA test account data after suite.", "Cleanup check", "Zero leftover dummy security test clutter remains cleanly."),
    ]
    for s in mob_sec_specs:
        add("Mobile Security & Abuse Controls", "MASVS / Abuse / Injection", s[0], s[1], s[2], s[3] if len(s)>3 else "Check", s[4] if len(s)>4 else "Passes securely.", "High", "High")

    assert len(cases) == 300, f"Expected 300 security cases, got {len(cases)}"
    return cases
