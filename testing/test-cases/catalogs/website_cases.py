"""300 unique Website test cases (WEB-001 to WEB-300) for LinkSafe AI Web (React 18 + Vite + TypeScript)."""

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
    automation: str = "Automated - Playwright",
    remarks: str = "",
) -> Dict[str, str]:
    return {
        "Test Case ID": f"WEB-{idx:03d}",
        "Platform": "Website (React / Vite / PHP Proxy)",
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


def build_website_cases() -> List[Dict[str, str]]:
    cases: List[Dict[str, str]] = []
    idx = 1

    def add(module, ttype, scenario, pre, steps, data, exp, pri="High", sev="High", auto="Automated - Playwright", rem=""):
        nonlocal idx
        cases.append(_make(idx, module, ttype, scenario, pre, steps, data, exp, pri, sev, auto, rem))
        idx += 1

    # 1. Launch, Routing & Auth Guards (WEB-001 .. WEB-015) -> 15 cases
    route_specs = [
        ("Website root URL loads without console errors or uncaught JS exceptions", "Vite dev server + PHP API online", "1. Open / in Chromium.\n2. Inspect console & page errors.", "http://127.0.0.1:5173/", "Zero uncaught console errors; guest guard redirects to /login.", "Critical", "Critical"),
        ("ProtectedRoute redirects unauthenticated /dashboard visit to /login", "Clear localStorage", "1. Navigate directly to /dashboard.\n2. Observe URL.", "No auth token", "Browser redirects cleanly to /login without flashing dashboard cards.", "Critical", "High"),
        ("ProtectedRoute blocks unauthenticated access to all 14 protected pages", "Clear localStorage", "1. Visit /incoming, /scanner, /history, /alerts, /radar, /saved, /reports, /tips, /learning, /faqs, /weekly-report, /settings, /scans/1.", "Logged out", "Every protected path enforces redirect to /login cleanly.", "Critical", "Critical"),
        ("GuestOnlyRoute redirects logged-in user visiting /login to /dashboard", "Valid session in localStorage", "1. Navigate to /login while authenticated.", "Valid auth token", "Redirects immediately to /dashboard.", "High", "Medium"),
        ("GuestOnlyRoute redirects logged-in user visiting /register to /dashboard", "Valid session in localStorage", "1. Navigate to /register while authenticated.", "Valid auth token", "Redirects cleanly to /dashboard.", "Medium", "Low"),
        ("Unknown catch-all route /non-existent-page resolves safely without white screen", "Authenticated user", "1. Navigate to /invalid-route-xyz.", "Any non-matching route", "AppRoutes catch-all redirects cleanly to /dashboard (or /login when logged out).", "High", "Medium"),
        ("Website page title and favicon render LinkSafe AI branding cleanly", "Browser open on /login", "1. Check document.title and favicon link.", "index.html", "Title identifies LinkSafe AI; favicon loads HTTP 200.", "Low", "Low"),
        ("Vite proxy forwards /linksafe_api requests cleanly without CORS block", "Frontend on :5173, Apache on :80", "1. Trigger login API call.\n2. Inspect XHR response status.", "/linksafe_api/api/auth/login", "Returns JSON directly via same-origin proxy cleanly.", "Critical", "Critical"),
        ("Deep link to /scans/{id} preserves route for valid scan after reload", "Logged in on /scans/{id}", "1. Refresh browser page (F5).", "Existing scan id", "AuthContext restores session from localStorage & /api/auth/me and reloads scan details.", "High", "Medium"),
        ("Hard browser reload on /scanner keeps route active when authenticated", "Logged in on /scanner", "1. Press F5.", "linksafe_auth_token present", "User remains on /scanner seamlessly.", "Medium", "Low"),
        ("Browser Back button navigates accurately across Sidebar route history", "Visited Dashboard -> Scanner -> History", "1. Click browser Back button twice.", "Browser history stack", "Navigates History -> Scanner -> Dashboard cleanly.", "Medium", "Low"),
        ("Stale/revoked token triggers automatic sign-out redirect via axios interceptor", "Inject invalid token in localStorage", "1. Set linksafe_auth_token='expired_dummy'.\n2. Open /dashboard.", "HTTP 401 response", "apiClient clears storage, fires unauthorizedListener, redirects to /login.", "Critical", "High"),
        ("Login attempt returning 401 does NOT wipe existing guest login form state", "On /login page", "1. Submit invalid credentials.\n2. Inspect interceptor behavior.", "isAuthAttempt=true", "Stays on /login showing error banner without infinite redirect.", "High", "Medium"),
        ("Production Vite build (`npm run build`) generates clean dist/ assets", "Node build env", "1. Execute tsc -b && vite build.", "web-app source", "Compiles cleanly with exit code 0 and static bundle assets.", "Critical", "High"),
        ("Direct URL visit to /verify-otp without recovery email state falls back cleanly", "No email passed via router state", "1. Open /verify-otp directly.", "Missing email state", "Handles gracefully or guides back to /forgot-password cleanly.", "Medium", "Medium"),
    ]
    for s in route_specs:
        add("Routing & App Shell", "Routing & Navigation", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 2. Registration Page (WEB-016 .. WEB-035) -> 20 cases
    reg_specs = [
        ("Successful website account creation persists user and enters /dashboard", "/register open", "1. Fill Full Name, unique Email, strong Password & Confirm.\n2. Click Create Account.", "QA Web User, Pass#2026!", "POST /api/auth/register returns 201, token saved, navigates to /dashboard.", "Critical", "Critical"),
        ("Register form blocks empty Full Name submit cleanly", "/register open", "1. Leave Name blank, fill others.\n2. Submit.", "Name: ''", "Browser/form validation prevents submission and highlights Name.", "High", "Medium"),
        ("Register form validates malformed email address format", "/register open", "1. Enter 'bad-email@' and submit.", "bad-email@", "Validation prevents submit cleanly with clear guidance.", "High", "Medium"),
        ("Live password rule indicator enforces >= 8 characters", "/register open", "1. Type 'Ab1!xy'.\n2. Check checklist UI.", "6-char password", "8-char rule displays unmet state; submit rejected.", "High", "High"),
        ("Live password rule indicator enforces uppercase character requirement", "/register open", "1. Type 'lowercase1!'.", "No uppercase", "Uppercase check fails visibly.", "High", "High"),
        ("Live password rule indicator enforces lowercase character requirement", "/register open", "1. Type 'UPPERCASE1!'.", "No lowercase", "Lowercase check fails visibly.", "High", "High"),
        ("Live password rule indicator enforces numeric digit requirement", "/register open", "1. Type 'StrongPass!'.", "No digit", "Numeric check fails visibly.", "High", "High"),
        ("Live password rule indicator enforces special character requirement", "/register open", "1. Type 'StrongPass12'.", "No special char", "Special character rule fails visibly.", "High", "High"),
        ("Register form shows clear error when Confirm Password does not match", "/register open", "1. Enter Strong#123 and Strong#124.\n2. Submit.", "Mismatch passwords", "Shows 'Passwords do not match' without calling API.", "High", "Medium"),
        ("Duplicate email registration surfaces server 409 error cleanly", "Existing account in MySQL", "1. Register with already registered email.", "Duplicate email", "Displays 'An account with this email address already exists.' banner.", "Critical", "High"),
        ("Password visibility toggle switches password input type cleanly", "/register open", "1. Type password.\n2. Click eye icon button.", "Show/hide button", "Toggles input type between 'password' and 'text'.", "Medium", "Low"),
        ("Submit button disables with spinner while registration POST is in flight", "/register open, throttled network", "1. Submit valid registration.\n2. Try clicking submit again.", "Valid form", "Prevents double account-creation POST call cleanly.", "High", "Medium"),
        ("Account created via Website successfully authenticates on Android API endpoint", "New user created on /register", "1. Register on Web.\n2. Call /api/auth/login simulating Android client.", "Shared MySQL DB", "Identical user ID & user_settings provisioned for both platforms.", "Critical", "Critical"),
        ("Register form accepts long international UTF-8 full name safely", "/register open", "1. Enter 80-char UTF-8 name.\n2. Submit.", "Unicode name", "Persists cleanly in MySQL utf8mb4 without truncation error.", "Low", "Low"),
        ("Footer 'Sign In' link navigates cleanly from /register to /login", "/register open", "1. Click 'Sign In'.", "Link click", "Routes cleanly to /login.", "Low", "Low"),
        ("Enter key inside Confirm Password input triggers form submission", "/register open", "1. Fill fields.\n2. Press Enter key.", "Keyboard Enter", "Submits form reliably using standard form onSubmit.", "Medium", "Low"),
        ("Registration network failure shows error banner without losing typed Name/Email", "API stopped", "1. Submit form while backend unreachable.", "Network offline", "Displays readable extractApiError toast/banner and preserves form text.", "High", "Medium"),
        ("Registration trims whitespace cleanly on email input", "/register open", "1. Submit '  trimmed_web@example.org  '.", "Spaces around email", "Creates normalized lowercase email without trailing-space failures.", "Medium", "Low"),
        ("SQL injection attempt inside Registration Full Name treated strictly as literal text or rejected", "/register open", "1. Submit Name \"QA'; DROP TABLE users;--\".\n2. Check DB.", "SQLi string", "Parameterized PDO executes safely with zero table modification.", "High", "Critical"),
        ("Register screen layout remains crisp and centered inside AuthShell on desktop & mobile", "/register at 1280px & 375px", "1. Inspect viewport rendering.", "AuthShell responsive CSS", "Zero horizontal scrollbar or overflowing card shadow.", "Medium", "Low"),
    ]
    for s in reg_specs:
        add("Authentication - Register", "Validation" if "enforces" in s[0] or "blocks" in s[0] else "Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 3. Login, Session & Logout (WEB-036 .. WEB-055) -> 20 cases
    login_specs = [
        ("Valid user login redirects to /dashboard and shows Welcome toast", "Registered test user", "1. Enter email & password on /login.\n2. Click Sign In.", "Registered QA account", "Sets linksafe_auth_token & user in localStorage; navigates to /dashboard.", "Critical", "Critical"),
        ("Invalid password shows clear error alert inside /login card", "Registered email", "1. Submit wrong password.", "WrongPass!99", "Shows 'Invalid email address or password.' without reload.", "Critical", "High"),
        ("Non-existent email displays generic auth failure (no email enumeration)", "/login open", "1. Submit nobody_here@example.org.", "Unknown email", "Shows generic invalid credentials message matching wrong-password UI.", "High", "High"),
        ("Password eye icon toggles aria-label ('Show password' / 'Hide password')", "/login open", "1. Type password.\n2. Click toggle button.", "ARIA check", "Toggles type='text'/'password' and updates accessible aria-label.", "Medium", "Low"),
        ("Empty login form submit blocked cleanly with prompt", "/login open", "1. Clear fields.\n2. Click Sign In.", "Empty form", "Shows validation notice without sending POST /login.", "High", "Medium"),
        ("Case-insensitive email matches registered lowercase MySQL record", "Registered qa_web@example.org", "1. Login with 'QA_WEB@EXAMPLE.ORG'.", "Uppercase email", "Logs in cleanly and displays user profile.", "Medium", "Low"),
        ("Logout button clears localStorage tokens, revokes server token, and returns to /login", "Authenticated on Web", "1. Click Logout in sidebar/topbar.", "POST /api/auth/logout", "Tokens deleted cleanly; navigating Back to /dashboard stays on /login.", "Critical", "Critical"),
        ("Website Logout preserves separate Android session token in user_tokens", "Logged in with 2 separate tokens", "1. Logout on Website.\n2. Call /api/auth/me with Android token.", "Multi-session tokens", "Web token deleted while Android token remains valid.", "Critical", "High"),
        ("Login Forgot Password link routes directly to /forgot-password", "/login open", "1. Click 'Forgot Password?'.", "Link click", "Opens /forgot-password cleanly.", "High", "Medium"),
        ("Login Create Account link routes directly to /register", "/login open", "1. Click 'Create Account'.", "Link click", "Opens /register cleanly.", "Medium", "Low"),
        ("Session persists when opening second browser tab on /dashboard", "Logged in tab 1", "1. Open http://127.0.0.1:5173/dashboard in tab 2.", "localStorage shared", "Tab 2 loads authenticated user seamlessly.", "High", "Medium"),
        ("Logout in tab 1 prevents stale protected actions cleanly in tab 2", "Two open tabs", "1. Logout in tab 1.\n2. Trigger scan in tab 2.", "Revoked token -> 401", "Tab 2 receives 401 and exits safely to /login.", "High", "High"),
        ("Switching accounts: logout User A -> login User B loads User B metrics cleanly", "User A & User B with distinct scans", "1. Logout A.\n2. Login B.\n3. Inspect Dashboard & History.", "Isolated user datasets", "User B never sees User A scan history or alerts.", "Critical", "Critical"),
        ("Login timeout message surfaces human-readable advice on network block", "Simulate slow/offline API", "1. Intercept /api/auth/login with network failure.", "No response", "Shows user-friendly PHP API unreachable message.", "High", "Medium"),
        ("Keyboard-only login (Tab + Enter) completes full sign-in accessibility flow", "/login open", "1. Tab to email -> type -> Tab to password -> type -> press Enter.", "Keyboard events", "Completes login without mouse click.", "Medium", "Medium"),
        ("Topbar / Sidebar displays logged-in user name and initials accurately", "Authenticated session", "1. Inspect Sidebar profile footer & account menu.", "user.name & user.email", "Displays exact account details cleanly.", "Medium", "Low"),
        ("Password field never persists plaintext secret into localStorage or sessionStorage", "Successful login", "1. Inspect localStorage/sessionStorage keys & values.", "Browser Storage check", "Only auth token & sanitized {id,name,email} stored; password absent.", "Critical", "Critical"),
        ("Login works in Dark Mode and Light Mode cleanly with readable contrast", "/login open", "1. Toggle theme if available / inspect dark class.", "Theme styles", "All labels, icons, and buttons keep high contrast.", "Low", "Low"),
        ("Double click on Sign In shows loading button state without duplicate token leak", "/login open", "1. Rapidly click Sign In twice.", "Concurrent click", "Disables button cleanly during submit.", "Medium", "Low"),
        ("Website login authenticates account originally created in Android mobile app", "User created via mobile API payload", "1. Login on /login with Android-created user.", "Cross-platform account", "Accesses identical Dashboard & History seamlessly.", "Critical", "Critical"),
    ]
    for s in login_specs:
        add("Authentication - Login & Session", "Authentication", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 4. OTP Password Recovery on Web (WEB-056 .. WEB-075) -> 20 cases
    web_otp_specs = [
        ("ForgotPasswordPage validates empty/invalid email before calling API", "/forgot-password open", "1. Submit blank or 'bad@' email.", "Invalid email", "Client validation warns without server request.", "High", "Medium"),
        ("ForgotPasswordPage Send OTP routes to /verify-otp with submitted email", "Registered user email", "1. Enter Gmail.\n2. Click Send Verification OTP.", "Registered email", "POST /api/auth/forgot-password returns 200 and opens /verify-otp.", "Critical", "Critical"),
        ("ForgotPasswordPage displays identical neutral confirmation for unknown email", "Unregistered email", "1. Enter unknown@example.org.\n2. Submit.", "Unknown email", "Shows generic confirmation matching valid email UX (anti-enumeration).", "High", "High"),
        ("VerifyOtpPage displays 6-digit OTP entry boxes and active 60s countdown timer", "On /verify-otp", "1. Observe timer text and Resend OTP disabled state.", "OTP step active", "Resend remains disabled while counting down cleanly.", "High", "Medium"),
        ("VerifyOtpPage supports pasting 6-digit OTP across boxes smoothly", "On /verify-otp", "1. Paste '123456' into first OTP box.", "6 digits", "All 6 digits fill accurately into boxes 1-6.", "Medium", "Low"),
        ("Valid 6-digit OTP submits cleanly and routes to /reset-password with grant", "Valid OTP from DB/inbox", "1. Enter valid OTP.\n2. Click Verify OTP.", "Valid 6-digit code", "Navigates to /reset-password with short-lived grant state.", "Critical", "Critical"),
        ("Wrong 6-digit OTP displays clear error without redirecting away", "Active OTP", "1. Enter '999999'.\n2. Click Verify OTP.", "Wrong OTP", "Displays HTTP 400 error message with attempts remaining.", "Critical", "High"),
        ("5 wrong OTP attempts locks verification on Web and prompts requesting new code", "Active OTP", "1. Submit invalid OTP 5 times on Web.", "5 failures", "Backend locks code; Web surfaces clear locked message.", "Critical", "Critical"),
        ("Resend OTP after 60s expiry sends fresh code and invalidates prior OTP", "Timer reaches 0s", "1. Click Resend OTP.\n2. Test old vs new OTP.", "Resend action", "Old code fails; new code verifies successfully.", "Critical", "High"),
        ("ResetPasswordPage contains only New Password & Confirm Password (no manual reset token box)", "Navigated from /verify-otp", "1. Inspect /reset-password form controls.", "Grant passed cleanly", "Manual Reset Token field removed; matches Android OTP UX.", "Critical", "High"),
        ("ResetPasswordPage enforces 5 password complexity rules & confirm match", "/reset-password open", "1. Submit weak or mismatched password.", "WeakPass", "Blocks weak/mismatched passwords cleanly.", "High", "High"),
        ("Successful Web password reset allows immediate Web & Android login with new password", "Valid grant + StrongNew#99", "1. Submit reset.\n2. Sign in on /login and API with new password.", "New password", "BCrypt updated cleanly across both platforms; old password rejected.", "Critical", "Critical"),
        ("Expired OTP (>10 min) rejected gracefully on /verify-otp", "Expired DB OTP", "1. Submit expired code.", "Expired OTP", "Displays expired notice cleanly.", "High", "High"),
        ("Expired reset grant (>15 min) rejected cleanly on /reset-password", "Expired grant", "1. Submit new password after 15 min expiry.", "Expired grant", "Displays expiration message and links back to /forgot-password.", "High", "Medium"),
        ("Replaying consumed reset grant fails cleanly on Web API", "Grant already used once", "1. Replay HTTP reset request with old grant.", "Used grant", "Rejected cleanly (single-use guarantee).", "Critical", "Critical"),
        ("Non-numeric keystrokes rejected inside VerifyOtpPage digit fields", "/verify-otp open", "1. Press letter keys 'abc!'.", "Non-digits", "Inputs only accept 0-9 digits.", "Medium", "Low"),
        ("Rate-limit cooldown error (429) surfaces retry countdown clearly on Web", ">5 OTP requests in 15m", "1. Request OTP excessively.", "HTTP 429", "Toast/banner communicates cooldown wait time clearly.", "High", "Medium"),
        ("OTP Back link navigates cleanly from /verify-otp to /forgot-password or /login", "/verify-otp open", "1. Click Change Email / Back to Login.", "Link click", "Routes cleanly without stuck state.", "Low", "Low"),
        ("Web password reset invalidates unused active OTPs automatically in MySQL", "User completes password reset", "1. Check password_resets rows for email.", "MySQL verification", "All open OTP rows marked used=1, hashes nulled.", "High", "High"),
        ("OTP flow responsive layout check on mobile 375px width keeps 6 digit boxes aligned", "/verify-otp at 375px", "1. Inspect 6-digit row width on small viewport.", "375x812", "All 6 OTP inputs fit on one horizontal line without overflow.", "Medium", "Medium"),
    ]
    for s in web_otp_specs:
        add("Password Recovery (OTP)", "Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 5. Dashboard (WEB-076 .. WEB-100) -> 25 cases
    dash_specs = [
        ("Dashboard renders all real KPI cards from /api/dashboard", "Logged in with scan history", "1. Visit /dashboard.\n2. Compare KPI numbers to API JSON.", "/api/dashboard", "Security Score, Total Scans, Safe Links, Threats Flagged, Unverified, Incoming, Saved match DB.", "Critical", "High"),
        ("Dashboard Recent Scan Activity displays latest 5-10 scans chronologically", "Multiple scans exist", "1. View Recent Scan Activity list.", "Recent scans feed", "Ordered newest first with status badge & domain.", "High", "Medium"),
        ("Clicking a Recent Scan row navigates cleanly to /scans/{id}", "Scan rows exist", "1. Click scan row in Dashboard.", "Scan ID", "Opens /scans/{id} full Scan Details view.", "High", "Medium"),
        ("Dashboard Weekly Analytics visualization renders cleanly from 7-day real counts", "Scans in past 7 days", "1. Inspect Weekly Analytics widget.", "Weekly breakdown", "Charts/bars reflect actual safe vs threat counts rather than hardcoded numbers.", "High", "Medium"),
        ("Dashboard 'Scan Now' top CTA navigates immediately to /scanner", "/dashboard open", "1. Click Scan Now button.", "Topbar/Hero CTA", "Opens /scanner cleanly.", "High", "Low"),
        ("Dashboard displays Incoming Links summary widget linking to /incoming", "/dashboard open", "1. Inspect Incoming Links summary card.\n2. Click View All.", "Incoming count", "Reflects real Pending/Scanned counts and routes to /incoming.", "High", "Medium"),
        ("Dashboard displays Security Tips preview linking to /tips", "/dashboard open", "1. Click Tips link on dashboard.", "Tips preview", "Routes cleanly to /tips.", "Low", "Low"),
        ("Zero-scan user Dashboard renders clean empty state without fabricated statistics", "Brand new user with 0 scans", "1. Open /dashboard on fresh user.", "0 rows in scans", "All counters read 0 with empty recent activity placeholder.", "Critical", "High"),
        ("Scan triggered from Android mobile app increments Web Dashboard KPIs upon refresh", "Android scans phishing URL", "1. Run mobile scan.\n2. Reload /dashboard.", "Cross-platform MySQL", "Total Scans & Threats Flagged increment immediately on Web.", "Critical", "Critical"),
        ("Dashboard Security Score drops realistically when phishing scans dominate history", "Add multiple Suspicious scans", "1. Scan 3 phishing links.\n2. Check Security Score.", "Mixed/Threat ratio", "Score updates dynamically reflecting threat exposure.", "Medium", "Medium"),
        ("Dashboard handles API /api/dashboard failure cleanly with error toast/retry state", "PHP API down", "1. Intercept /api/dashboard 500.\n2. Observe UI.", "HTTP 500", "Displays error state cleanly instead of unhandled React crash boundary.", "High", "High"),
        ("Dashboard Backend Connection indicator reflects FastAPI ONNX / API health status", "FastAPI running", "1. Inspect topbar/dashboard status badge.", "/api/intel/status", "Indicates ONNX engine configured & reachable.", "Medium", "Medium"),
        ("Dashboard dark mode styling applies clean surface borders without white flash", "Toggle Dark Mode ON", "1. Navigate to /dashboard.", "ThemeContext=dark", "Navy dark cards, crisp typography, accessible contrast maintained.", "Medium", "Low"),
        ("Dashboard light mode preserves clean blue/white SaaS color system", "Toggle Dark Mode OFF", "1. Inspect cards & accents.", "ThemeContext=light", "Clean light blue-white cards match design palette.", "Low", "Low"),
        ("Clicking Notifications bell icon in Topbar opens /alerts cleanly", "Topbar visible", "1. Click Bell icon.", "Unread alerts", "Navigates to /alerts displaying synchronized notifications.", "Medium", "Low"),
        ("Clicking Reports card opens /reports cleanly", "/dashboard open", "1. Click Reports shortcut.", "Reports count", "Routes to /reports.", "Low", "Low"),
        ("Dashboard KPI tooltips/sublabels remain readable without overlapping cards at 1024px", "1024x768 tablet viewport", "1. Resize browser to 1024px wide.", "Grid layout", "Cards wrap gracefully in clean CSS grid columns.", "Medium", "Medium"),
        ("Dashboard avoids infinite re-fetch loops on mount (network count = 1)", "Open DevTools Network tab", "1. Load /dashboard and wait 5s.", "XHR count", "Executes single clean /api/dashboard request on mount.", "High", "Medium"),
        ("Saved Links KPI decrements immediately when user unsaves a link and returns to Dashboard", "User unsaves link", "1. Unsave on /saved.\n2. Visit /dashboard.", "Live count sync", "Saved Links KPI reflects decremented count accurately.", "Medium", "Low"),
        ("Unverified Links counter tallies 'Unable to Verify' scans separately from Safe links", "User scanned example.com + .onion", "1. Inspect Dashboard Unverified KPI.", "Unverified scans", "Count increments strictly on Unable to Verify status.", "High", "High"),
        ("Loading skeletons display cleanly while Dashboard JSON awaits slow network", "2s artificial delay on /api/dashboard", "1. Open /dashboard.\n2. Observe loading state.", "Throttled network", "Smooth skeleton placeholders show before metrics pop in.", "Low", "Low"),
        ("Weekly Report CTA on Dashboard routes directly to /weekly-report", "/dashboard open", "1. Click Weekly Report button.", "Navigation click", "Opens /weekly-report.", "Medium", "Low"),
        ("Dashboard Recent Activity formats long URL domains cleanly without table blowout", "Long 180-char subdomain scanned", "1. View Recent Activity.", "Long domain string", "Applies CSS truncate / break-all cleanly.", "Medium", "Low"),
        ("Deleting a scan on /history decrements Dashboard Total Scans on revisit", "Delete 1 scan on /history", "1. Delete scan.\n2. Navigate back to /dashboard.", "DB row deleted", "Total Scans decreases by 1.", "High", "Medium"),
        ("Dashboard keyboard navigation cycles through action buttons logically", "/dashboard open", "1. Tab through Quick Actions & Recent Rows.", "Tab order", "Visible focus rings appear on all interactive links/buttons.", "Medium", "Low"),
    ]
    for s in dash_specs:
        add("Dashboard", "Functional & UI", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 6. Universal Scanner - URL Mode (WEB-101 .. WEB-145) -> 45 cases
    web_url_specs = [
        ("Scanner auto-detects single HTTPS URL input cleanly via detectScannerInput", "/scanner open", "1. Type https://github.com.\n2. Observe mode badge.", "https://github.com", "Input indicator automatically shows Single URL Scan mode.", "High", "Medium"),
        ("Scanning https://github.com displays Safe verdict with ONNX + Allowlist transparency", "/scanner open", "1. Submit https://github.com.", "https://github.com", "Displays Safe status card, HTTPS valid, checked indicators, no fake confidence if allowlisted.", "Critical", "Critical"),
        ("Scanning http://paypal-security-verify.xyz/login flags Suspicious with ONNX + XAI reasons", "/scanner open", "1. Submit phishing URL.", "http://paypal-security-verify.xyz/login", "Displays Suspicious badge, HTTP warning, .xyz TLD, brand lookalike target 'paypal'.", "Critical", "Critical"),
        ("Scanning http://free-prize-win.xyz/claim-bonus creates Security Alert automatically", "/scanner open", "1. Submit scam URL.\n2. Visit /alerts.", "http://free-prize-win.xyz/claim-bonus", "Generates Suspicious verdict AND persists Security Alert in MySQL notifications table.", "Critical", "High"),
        ("Scanning bare domain without protocol (stackoverflow.com/questions) normalizes & succeeds", "/scanner open", "1. Type stackoverflow.com/questions.\n2. Scan.", "stackoverflow.com/questions", "Normalizes cleanly and scans without URL syntax rejection.", "High", "Medium"),
        ("Scanning https://example.com classifies Demonstration Domain / Not Verified (never Verified Clean)", "/scanner open", "1. Submit https://example.com.", "https://example.com", "Displays Demonstration Domain warning clearly separating ML score from verification.", "Critical", "Critical"),
        ("Scanning .onion v3 hidden-service triggers Offline .onion Format Analyzer cleanly", "/scanner open", "1. Submit .onion v3 URL.", "duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion", "Shows Unable to Verify + explicit statement that dark-web network was not crawled.", "High", "Medium"),
        ("Scanning unsupported scheme ftp://example.org/file.zip blocked offline as Unable to Verify", "/scanner open", "1. Submit ftp:// URL.", "ftp://files.example.org/archive.zip", "Reports Unsupported protocol 'ftp://' safely.", "High", "Medium"),
        ("Scanning private/loopback SSRF target http://127.0.0.1:8000/predict blocked by backend guard", "/scanner open", "1. Submit loopback URL.", "http://127.0.0.1:8000/predict", "Triggers SSRF & Private Network Guard (Suspicious) without probing internal port.", "Critical", "Critical"),
        ("Scanning cloud metadata SSRF target http://169.254.169.254/latest/meta-data/ blocked", "/scanner open", "1. Submit metadata URL.", "http://169.254.169.254/latest/meta-data/", "Blocked safely at SSRF validation layer.", "Critical", "Critical"),
        ("Scanning raw IPv4 URL (http://203.0.113.45/secure-bank/login) lists raw IP indicator", "/scanner open", "1. Submit IPv4 login link.", "http://203.0.113.45/secure-bank/login", "Flags 'IP address used instead of domain' + unencrypted HTTP.", "High", "High"),
        ("Scanning URL with '@' authority trick (https://google.com@bad-site.xyz) flags Suspicious", "/scanner open", "1. Submit @ obfuscated URL.", "https://google.com@bad-site.xyz", "Extracts has_at_symbol=1 and flags credential masking risk.", "High", "High"),
        ("Scanning shortened URL (https://tinyurl.com/demo-safe-test) warns about concealed target", "/scanner open", "1. Submit shortened URL.", "https://tinyurl.com/demo-safe-test", "Flags tiny_url=1 & Unable to Verify / unverified redirect caution.", "High", "Medium"),
        ("Quick Sample chips (Safe URL, Suspicious URL, Multi-URL SMS, Message Without URL) populate input", "/scanner open", "1. Click each of the 4 Quick Example buttons.", "QUICK_EXAMPLES", "Each button replaces textarea value and updates auto-detected mode badge cleanly.", "High", "Medium"),
        ("Paste button reads clipboard permission gracefully and populates textarea cleanly", "/scanner open", "1. Click Paste with clipboard mock text vs denied permission.", "Clipboard API", "Populates input cleanly when allowed or shows friendly fallback toast when blocked.", "Medium", "Low"),
        ("Clear button resets textarea & clears previous scan result panel cleanly", "Prior scan result visible", "1. Click Clear / X icon.", "Non-empty state", "Clears textarea cleanly to empty state.", "High", "Low"),
        ("Source App selector dropdown attaches selected channel tag to scan record", "/scanner open", "1. Select 'WhatsApp' from Source select.\n2. Scan URL.", "Source='WhatsApp'", "Persists source='WhatsApp' in DB and displays badge on History/ScanDetails.", "High", "Medium"),
        ("Empty input Scan click shows helpful validation toast without API request", "/scanner open, blank textarea", "1. Click Scan Now.", "''", "Shows info/error toast; zero HTTP requests issued.", "High", "Medium"),
        ("4-stage progress animation steps cleanly while FastAPI/PHP processes URL", "Scan in progress", "1. Intercept 2s delay.\n2. Click Scan Now.", "SCAN_STAGES", "Cycles stage labels cleanly and disables duplicate Scan Now clicks.", "Medium", "Low"),
        ("ONNX engine online pill reflects /api/intel/status response accurately", "/scanner open", "1. Check top header ONNX status pill.", "python_ml.configured", "Shows accurate Online/Offline ML status rather than static lie.", "High", "Medium"),
        ("ScanResultView displays Save Link toggle and immediately updates Bookmark state", "URL scan result shown", "1. Click Save Link on result view.\n2. Refresh /saved.", "POST /api/saved", "Toggles button to Saved and persists bookmark cleanly.", "Critical", "High"),
        ("ScanResultView 'Report False Verdict / Phishing' button opens /reports prefilled", "Scan result visible", "1. Click Report CTA on result.", "Prefilled state", "Opens /reports with URL pre-populated cleanly.", "Medium", "Low"),
        ("ScanResultView distinguishes Calibrated SVM Confidence vs N/A when uncalibrated", "Compare standard SVM prediction vs Allowlist/SSRF guard", "1. Inspect confidence display in both cases.", "confidence_calibrated flag", "Never prints fabricated confidence when confidence_calibrated=false.", "Critical", "High"),
        ("ScanResultView expands URL Feature Breakdown (Length, HTTPS, Dots, Subdomains, Hyphens)", "Completed URL scan", "1. Inspect Technical Feature grid.", "features JSON object", "Displays exact numerical & boolean features matching backend.", "High", "Medium"),
        ("Scanner prefills URL seamlessly when routed via navigation state from IncomingLinks/History", "Trigger Re-Scan / Inspect from other page", "1. Click Rescan link CTA.", "location.state.prefill", "Textarea pre-populates automatically on load.", "High", "Medium"),
        ("Scanner trims trailing comma/period pasted accidentally after URL", "/scanner open", "1. Paste 'https://github.com,'.\n2. Scan.", "Trailing punctuation", "Normalizes cleanly or scans URL without invalid suffix crash.", "Medium", "Low"),
        ("Scanner handles malformed URL without TLD ('http://localhosttest') safely", "/scanner open", "1. Enter 'http://invalidhost'.\n2. Scan.", "No dot in host", "Returns validation / Unable to Verify notice cleanly.", "High", "Medium"),
        ("Scanning >2048-character URL triggers clean validation error without 500 crash", "/scanner open", "1. Paste 2200-char URL.\n2. Scan.", "2200 chars", "Shows friendly validation error message.", "Medium", "Medium"),
        ("Scanning URL with SQL quotes in query string does not corrupt JSON or DB", "/scanner open", "1. Scan https://example.org/?q='OR'1'='1.", "SQL quote query", "Escaped safely in PDO and displayed harmlessly as plain text.", "Critical", "Critical"),
        ("Scanning URL with XSS script payload in query parameter renders text-only (no alert execution)", "/scanner open", "1. Scan https://example.org/?q=<script>alert(1)</script>.", "XSS query string", "React renders encoded text; zero JS execution occurs.", "Critical", "Critical"),
        ("Scanning multi-subdomain impersonation (https://secure.paypal.com.verify-account.club) flags Suspicious", "/scanner open", "1. Scan multi-subdomain trap.", "brand_in_subdomain=1", "Flags brand_in_subdomain & risky .club TLD clearly.", "Critical", "High"),
        ("Scanning Punycode IDN domain (https://xn--pypal-4ve.com/login) handles cleanly", "/scanner open", "1. Scan Punycode URL.", "xn--pypal-4ve.com", "Analyzes structure safely without unicode decoding crash.", "Medium", "Medium"),
        ("Scan verdict NEVER contains an auto-clickable unsafe `<a href>` auto-redirect", "Suspicious result displayed", "1. Inspect DOM element of result URL.", "Suspicious result", "Rendered safely as inert text/code rather than hazardous auto-navigating link.", "Critical", "High"),
        ("FastAPI unreachable degrades cleanly to Unable to Verify or clear server error banner", "FastAPI :8000 stopped temporarily", "1. Scan URL while FastAPI off.", "ML service offline", "Never claims a URL is Safe when ML engine is down.", "Critical", "Critical"),
        ("Web Scanner result for identical URL matches Android Scanner verdict & features 100%", "Same URL scanned on Android and Web", "1. Compare Android ScanDetails vs Web ScanResultView JSON.", "Shared PHP+ONNX API", "Status, prediction, risk_score, and XAI reasons align identically.", "Critical", "Critical"),
        ("URL with double slashes or uppercase path preserves exact normalized display", "/scanner open", "1. Scan HTTPS://GitHub.COM/Explore.", "Mixed case URL", "Displays normalized URL and domain 'github.com' accurately.", "Low", "Low"),
        ("Scanning URL containing encoded spaces (%20) processes without server error", "/scanner open", "1. Scan https://example.org/files/my%20doc.pdf.", "Encoded spaces", "Processed smoothly with HTTP 201.", "Low", "Low"),
        ("Scanning URL on non-standard port (:8443) extracts clean domain cleanly", "/scanner open", "1. Scan https://portal.example.org:8443/login.", "Custom port 8443", "Extracts host cleanly without corrupting TLD analysis.", "Medium", "Low"),
        ("Scan timeout (>30s slow network) resets loading spinner and shows timeout toast", "Slow proxy timeout", "1. Delay /api/scans > 31s.", "Axios timeout 30000ms", "Displays extractApiError timeout message; form unlocks for retry.", "High", "High"),
        ("HTTP to HTTPS downgrade / HTTP-only login form triggers clear unencrypted warning", "/scanner open", "1. Scan http://account-portal-check.org/login.", "Unencrypted HTTP", "XAI flags missing HTTPS encryption in transit.", "High", "High"),
        ("Scan Details deep link button 'Open Full Forensic View' opens /scans/{id}", "Single URL scan completed", "1. Click View Full Details / History ID.", "New scan.id", "Navigates directly to /scans/{id}.", "Medium", "Low"),
        ("Repeat scanning same URL creates clean timestamped record without duplicate UI lock", "/scanner open", "1. Scan https://github.com twice in a row.", "Repeat scan", "Both complete cleanly and reflect in History.", "Low", "Low"),
        ("URL containing percent-encoded %40 userinfo obfuscation triggers obfuscation warning", "/scanner open", "1. Scan http://bank.com%40phish.top/login.", "Encoded @", "Detects obfuscation trait and flags elevated risk.", "High", "High"),
        ("Source selector persists choice cleanly when running consecutive scans in same session", "/scanner open", "1. Choose Telegram.\n2. Scan 2 links sequentially.", "Source persistence", "Both scans saved with source='Telegram'.", "Low", "Low"),
        ("URL containing unusually long path (>150 chars) lists unusual URL length indicator", "/scanner open", "1. Scan 180-char query/path URL.", "Long path URL", "Explains unusual URL length metric truthfully without false phishing claim alone.", "Medium", "Low"),
    ]
    for s in web_url_specs:
        add("Universal Scanner (URL)", "ML & Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 7. Universal Scanner - Message & Multi-URL Mode (WEB-146 .. WEB-170) -> 25 cases
    web_msg_specs = [
        ("Scanner auto-detects multi-word prose as Message Scanner mode", "/scanner open", "1. Paste 'Hello, meet tomorrow at college!'.\n2. Check mode badge.", "Prose without URL", "Mode pill switches automatically to Message Scanner (0 URLs).", "High", "Medium"),
        ("TEST A (Web): Normal message without URL returns Low Risk & 0 wording alerts", "/scanner open", "1. Scan 'Hey! How are you? We are meeting tomorrow at college. See you there!'.", "Test A fixture", "Overall: Low Risk, Message Risk: Low, 0 URL cards rendered.", "Critical", "Critical"),
        ("TEST B (Web): High-risk urgency wording + https://example.com returns Overall Suspicious", "/scanner open", "1. Scan 'URGENT! Your account will be suspended today. Verify your account immediately at https://example.com'.", "Test B fixture", "Shows Message Risk High, example.com Demo/Unverified, Overall: Suspicious.", "Critical", "Critical"),
        ("TEST C (Web): Suspicious prize claim without URL executes Layer 1 analysis cleanly", "/scanner open", "1. Scan 'Congratulations! You have won a free prize. Claim your reward immediately!'.", "Test C fixture", "Layer 1 identifies Prize/Reward & Urgency indicators cleanly without URLs.", "Critical", "Critical"),
        ("TEST D (Web): Normal wording + https://example.com classifies Unable to Verify (not Safe)", "/scanner open", "1. Scan 'Please visit our college website at https://example.com for the event information.'.", "Test D fixture", "Separates Low Message Risk from Demonstration Domain / Not Verified URL.", "Critical", "Critical"),
        ("TEST E (Web): Benign wording + phishing URL drives Overall Suspicious", "/scanner open", "1. Scan 'Please check this website: http://paypal-security-verify.xyz/login'.", "Test E fixture", "Overall Suspicious because Layer 2 URL risk is high.", "Critical", "Critical"),
        ("Multi-URL SMS sample scans multiple distinct URLs independently in one request", "/scanner open", "1. Click 'Multi-URL SMS' quick sample and Scan Now.", "github.com + paypal-security-verify.xyz", "Displays individual result cards for BOTH URLs plus overall Suspicious verdict.", "Critical", "High"),
        ("Duplicate URLs repeated 3 times in one SMS are deduplicated cleanly", "/scanner open", "1. Scan SMS repeating https://github.com 3 times.", "3x same URL", "Only 1 extracted URL card shown and scanned once.", "High", "High"),
        ("OTP/PIN credential harvesting SMS without URL triggers High Message Risk", "/scanner open", "1. Scan 'Confirm your ATM PIN and share OTP verification code now'.", "Credential lure", "Flags Sensitive Information Solicitation (High).", "High", "High"),
        ("Payment fee scam SMS ('pay redelivery fee via UPI immediately') flags Payment Risk", "/scanner open", "1. Scan 'Customs fee pending, pay fee via UPI payment immediately'.", "Payment scam", "Flags Suspicious Payment Request indicator cleanly.", "High", "High"),
        ("Privacy verification: Message text never stored in MySQL after Message Scan", "Logged in + DB inspection", "1. Scan private SMS containing secret phrase + https://github.com.\n2. Query DB.", "Private SMS phrase", "Only extracted URL row saved in scans; private text absent from DB.", "Critical", "Critical"),
        ("Message exceeding 5000 characters surfaces clear HTTP 400 validation notice", "/scanner open", "1. Submit 5200-char text.", "5200 chars", "API rejects >5000 chars gracefully and displays clean toast.", "Medium", "Medium"),
        ("Message Scanner handles 10 distinct URLs cleanly within 45s client timeout", "/scanner open", "1. Submit SMS with 10 URLs.", "10 URLs", "All 10 URL cards return cleanly with per-URL verdicts.", "Medium", "Medium"),
        ("Clicking Bookmark on an individual URL inside Multi-URL result saves that specific scan", "Multi-URL result rendered", "1. Click Save on URL #2.", "Extracted scan ID", "Bookmarks URL #2 cleanly into /saved.", "High", "Medium"),
        ("Explanation box summarizes conflicting Layer 1 & Layer 2 signals understandably", "Test B executed", "1. Read Final Assessment summary text.", "Conflict wording", "Clear user-readable explanation states high-risk wording overrides low-risk ML URL.", "High", "Medium"),
        ("Message with HTML entities (`https://example.org/?a=1&amp;b=2`) extracts valid URL cleanly", "/scanner open", "1. Scan message with `&amp;` URL.", "HTML entity URL", "Extracts unescaped URL properly without broken query params.", "Medium", "Medium"),
        ("Message with `.onion` address marks URL Unable to Verify offline cleanly", "/scanner open", "1. Scan SMS referencing .onion mirror.", ".onion text", "Does not access Tor network; marks URL Unable to Verify.", "High", "Medium"),
        ("Web Message Scanner verdict matches Android Message Scanner 100% for identical SMS", "Tests A-E run on both platforms", "1. Compare API JSON from Web vs Android.", "Identical SMS payload", "Identical message_risk_level, extracted URLs, overall_status, and warnings.", "Critical", "Critical"),
        ("Message containing phone numbers and email addresses does NOT trigger false URL extraction", "/scanner open", "1. Scan 'Call 555-0199 or email support@college.edu tomorrow.'.", "No HTTP links", "0 URLs detected; Low Risk.", "High", "High"),
        ("SMS with mixed HTTP phishing + Safe HTTPS link marks Overall Suspicious (strictest wins)", "/scanner open", "1. Scan SMS containing Safe + Suspicious links.", "Safe + Suspicious", "Combined verdict elevates to Suspicious.", "Critical", "High"),
        ("Save toggle visibility suppressed cleanly when save_url_scans is disabled", "API parameter save_url_scans=false", "1. Inspect ephemeral message scan response.", "Non-persisted mode", "Returns ephemerally formatted scans without DB pollution.", "Medium", "Low"),
        ("Empty whitespace-only message rejected cleanly before submission", "/scanner open", "1. Paste newlines/spaces only.\n2. Submit.", "Whitespace", "Blocks empty scan cleanly.", "Medium", "Low"),
        ("Multi-line WhatsApp chat paste retains formatting cleanly while scanning URLs", "/scanner open", "1. Paste 8-line WhatsApp copy-paste containing timestamp `[10:15]` + URL.", "WhatsApp copy", "Strips timestamp bracket syntax cleanly and scans URL.", "High", "Medium"),
        ("XSS inside pasted SMS body renders completely escaped inside warning/summary UI", "/scanner open", "1. Scan `<img src=x onerror=alert(1)> http://bad-phish.xyz`.", "XSS + URL", "Zero script execution; URL extracted & scanned safely.", "Critical", "Critical"),
        ("Network drop during multi-URL scan resets loading overlay cleanly", "Stop backend mid-scan", "1. Trigger message scan while PHP unavailable.", "Network failure", "Displays error toast and preserves user textarea text.", "High", "High"),
    ]
    for s in web_msg_specs:
        add("Universal Scanner (Message)", "AI Accuracy & Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 8. Incoming Links Module on Website (WEB-171 .. WEB-190) -> 20 cases
    inc_specs = [
        ("IncomingLinksPage displays URL, Source App badge, Timestamp, and Pending/Safe/Suspicious status", "/incoming open with Android-captured links", "1. Open /incoming.\n2. Verify row metadata.", "Seeded/synced incoming rows", "Renders complete metadata plus Scan, Save, and Delete buttons per row.", "Critical", "High"),
        ("Clicking Scan on Pending incoming link scans via Linear SVM ONNX & updates row live", "Pending incoming link exists", "1. Click Scan button on Pending link.\n2. Wait for response.", "POST /api/incoming-links/{id}/scan", "Transitions Pending -> Safe/Suspicious/Unable to Verify cleanly.", "Critical", "Critical"),
        ("Clicking Save on scanned incoming link bookmarks it to /saved", "Scanned incoming link", "1. Click Save button.\n2. Visit /saved.", "POST /api/incoming-links/{id}/save", "Bookmarks associated scan into Saved Links cleanly.", "High", "Medium"),
        ("Clicking Delete removes incoming link from Web & syncs deletion with Android", "Incoming link present", "1. Click Delete button.\n2. Reload page & check Android.", "DELETE /api/incoming-links/{id}", "Row disappears permanently from DB & both UIs.", "High", "High"),
        ("IncomingLinks filter tabs (All, Pending, Safe, Suspicious, Unable to Verify) filter accurately", "Mixed status incoming queue", "1. Select each filter pill.", "Status filters", "Lists strictly match selected status.", "High", "Medium"),
        ("IncomingLinks search bar filters by URL domain or Source App cleanly", "WhatsApp + Gmail incoming rows", "1. Search 'WhatsApp' or 'gmail' or domain.", "Search string", "Displays matching incoming link records immediately.", "High", "Medium"),
        ("Incoming link captured on Android notification appears on Website /incoming automatically on refresh", "Android intercepts Gmail/WhatsApp link", "1. Capture link via Android API.\n2. Refresh /incoming.", "Shared MySQL incoming_links", "Displays Android source_app (e.g., WhatsApp/Gmail) and exact received timestamp.", "Critical", "Critical"),
        ("Website NEVER claims to read Android OS notifications directly in browser", "/incoming info banner check", "1. Read informational helper copy on /incoming.", "Privacy & architecture note", "Clearly states links sync from Android companion NotificationListenerService.", "High", "Medium"),
        ("Scanning Pending incoming link also appends scan details & XAI reasons cleanly", "Pending phishing incoming link", "1. Click Scan.\n2. Click View Reason / Expand details.", "XAI reasons list", "Shows real ONNX & feature reasons explaining why Suspicious or Safe.", "High", "High"),
        ("Incoming links empty state displays helpful Android Companion setup guidance", "User has 0 incoming links", "1. Open /incoming on fresh account.", "0 incoming rows", "Shows helpful onboarding card instead of broken blank list.", "Medium", "Low"),
        ("Manual Refresh button re-fetches /api/incoming-links cleanly", "/incoming open", "1. Click Refresh icon/button.", "GET /api/incoming-links", "Polls updated queue cleanly without full browser reload.", "Medium", "Low"),
        ("Duplicate click on Scan button disables button while scan is executing", "Pending link present", "1. Double click Scan swiftly.", "Pending item", "Executes single scan request cleanly.", "Medium", "Low"),
        ("Long incoming URL wraps cleanly inside card without breaking mobile/desktop grid", "190-char incoming URL", "1. Inspect /incoming card at 375px & 1440px.", "190-char URL", "Wraps via break-all/truncate without horizontal scrollbar.", "Medium", "Low"),
        ("Save button unavailable or triggers scan-first guard cleanly on un-scanned Pending item if required", "Pending item", "1. Inspect Scan vs Save workflow on Pending row.", "Pending item", "Ensures Bookmark either scans first or cleanly associates scan_id per controller.", "Medium", "Medium"),
        ("Filter counts badge updates automatically after deleting an item", "Filter 'Pending (2)'", "1. Delete 1 Pending link.", "Count recalculation", "Pending count updates cleanly to 1.", "Medium", "Low"),
        ("Cross-user isolation: User B never sees User A captured incoming links", "User A has incoming link", "1. Login User B.\n2. Open /incoming.", "Two users", "Displays 0 items for User B.", "Critical", "Critical"),
        ("Clicking XAI/Details on scanned incoming link shows Safe Checks vs Risk Indicators", "Safe & Suspicious incoming rows", "1. Expand explanation panel.", "XAI array", "Displays exact checks passed or risk reasons detected.", "High", "High"),
        ("Source App icon/badge visually distinguishes WhatsApp, Gmail, Telegram, Instagram, Chrome", "Multiple source apps present", "1. Inspect source tags across rows.", "source_app labels", "Badges display clear source app names accurately.", "Low", "Low"),
        ("API error during Incoming Links fetch displays friendly toast/retry state", "Backend offline", "1. Fail GET /api/incoming-links.", "HTTP 500", "Handles gracefully without blank white crash.", "Medium", "Medium"),
        ("Incoming link with Suspicious verdict on Scan creates Security Alert record automatically", "Pending phishing link", "1. Scan phishing link on /incoming.\n2. Check /alerts.", "Alert creation", "Adds corresponding alert notification seamlessly.", "High", "High"),
    ]
    for s in inc_specs:
        add("Incoming Links", "Functional & Integration", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 9. Scan History & Scan Details (WEB-191 .. WEB-215) -> 25 cases
    hist_specs = [
        ("HistoryPage loads scans paginated/sorted newest first from /api/scans", "User has 10+ scans", "1. Open /history.", "GET /api/scans?limit=200", "Renders list matching DB chronological order.", "High", "Medium"),
        ("History filter tabs (All / Safe / Suspicious / Malicious / Unable to Verify) work accurately", "Mixed verdict history", "1. Click each filter button.", "Query ?filter=...", "Updates displayed scan rows matching status.", "High", "High"),
        ("History debounced search input filters by domain or URL substring cleanly", "Scans include github & paypal", "1. Type 'paypal' in search box.\n2. Wait 350ms.", "useDebounce hook", "Triggers single filtered API query returning matching rows.", "High", "Medium"),
        ("Clicking any scan row navigates to /scans/{id} ScanDetailsPage", "Scan row visible", "1. Click scan title or View Details button.", "Scan ID", "Opens /scans/{id} showing full forensics & XAI view.", "High", "Medium"),
        ("Deleting single scan removes it from Website History & Android Scan History", "History item present", "1. Click Delete on scan.\n2. Confirm.\n3. Verify Android History.", "DELETE /api/scans/{id}", "Deleted from MySQL; absent from both platforms.", "Critical", "High"),
        ("Clear All History button clears all user scans after confirmation", "History populated", "1. Click Clear All History.\n2. Confirm.", "DELETE /api/scans", "All user scans removed cleanly; empty state displays.", "Critical", "High"),
        ("Bookmark icon on History row toggles Saved state live cleanly", "Unsaved scan in History", "1. Click Bookmark icon on row.\n2. Visit /saved.", "POST /api/saved", "Row marked Saved and added to Saved Links.", "High", "Medium"),
        ("ScanDetailsPage renders URL structure features, HTTPS badge, Detection Method & XAI list", "On /scans/{id}", "1. Inspect all sections on ScanDetailsPage.", "ScanRecord payload", "Displays accurate features, verification status, ML verdict & explanation.", "Critical", "High"),
        ("ScanDetailsPage 'Scan Again' triggers fresh analysis of same URL cleanly", "On /scans/{id}", "1. Click Re-Scan / Scan Again.", "Prefilled /scanner", "Navigates or re-scans URL cleanly.", "Medium", "Low"),
        ("ScanDetailsPage displays appropriate 404/error state for nonexistent or unauthorized Scan ID", "Visit /scans/9999999", "1. Navigate manually to invalid ID.", "Nonexistent scan ID", "Shows clean 'Scan record not found' feedback with Back button.", "High", "Medium"),
        ("History page resets filter cleanly via 'Reset Filters' CTA when search finds 0 rows", "Search 'zzzzzzno_match'", "1. Search unmatched string.\n2. Clear search.", "Empty filtered state", "Shows friendly no-match message and restores list cleanly on clear.", "Medium", "Low"),
        ("Android URL scans immediately sync into Web HistoryPage", "Scan executed on Android", "1. Scan https://kotlinlang.org/docs/home.html on mobile.\n2. Reload /history.", "Synced MySQL scans", "Appears in Web History with source tag and exact timestamp.", "Critical", "Critical"),
        ("ScanDetailsPage hides confidence percent cleanly when confidence_calibrated=false", "Allowlisted or Demo domain scan detail", "1. Open ScanDetails for https://example.com or allowlisted scan.", "confidence_calibrated=false", "Displays N/A / Uncalibrated badge instead of fabricated 99% confidence.", "Critical", "High"),
        ("Deleting scan currently also bookmarked removes bookmark gracefully via FK CASCADE", "Scan is both in scans & saved_links", "1. Delete scan on /history.\n2. Check /saved.", "ON DELETE CASCADE", "No orphan record remains in Saved Links.", "High", "High"),
        ("History CSV/JSON export or print view (browser print cleanly formatted) preserves readability", "On /history or /scans/{id}", "1. Trigger Print preview.", "CSS layout", "No clipped text across margins.", "Low", "Low"),
        ("Search query containing SQL wildcards ('%' or '_') or quotes fails safely", "On /history search", "1. Search `%27' OR 1=1`.", "Special chars in search", "Returns 0 or literal match cleanly with zero SQL syntax error.", "High", "High"),
        ("Combine Filter ('Suspicious') + Search ('xyz') simultaneously", "History populated", "1. Select Suspicious.\n2. Type 'xyz'.", "Combined filter+search", "Displays intersection of Suspicious AND 'xyz' scans.", "Medium", "Low"),
        ("Long timestamp and source label maintain clean alignment across History table rows", "20 rows on desktop & tablet", "1. Inspect row column widths.", "Responsive table/cards", "No jagged wrapping or broken alignment.", "Low", "Low"),
        ("ScanDetailsPage back button returns to exact source page cleanly", "Navigated /history -> /scans/{id}", "1. Click Back CTA.", "Browser history back", "Returns cleanly to /history.", "Low", "Low"),
        ("Hover states on History action icons show clear tooltips/titles", "On /history", "1. Hover Delete and Bookmark icons.", "title / aria-label", "Descriptive accessible action label displays.", "Low", "Low"),
        ("Scan created via Message Scanner (multi-URL) links cleanly from History to ScanDetails", "Multi-URL message scan saved URLs", "1. Click message-sourced scan in /history.", "source='Message Scanner'", "Opens /scans/{id} displaying source='Message Scanner'.", "Medium", "Low"),
        ("History handles >100 scan rows cleanly without UI lag or DOM freeze", "Seed 120 scans for test account", "1. Open /history.\n2. Scroll through list.", "120 rows", "Renders smoothly under 1s.", "Medium", "Medium"),
        ("Cancel confirmation on Clear All History leaves all scan records untouched", "Confirmation dialog shown", "1. Click Clear All -> Cancel.", "Cancel dialog", "0 records deleted.", "High", "Medium"),
        ("History reflects bookmark changes performed on Android immediately on refresh", "Bookmark saved on Android", "1. Save link on Android.\n2. Refresh Web /history.", "Shared saved_links", "Bookmark icon highlights active on Web History row.", "High", "Medium"),
        ("Error banner displays cleanly if DELETE /api/scans/{id} fails with 500", "Simulate server 500 on delete", "1. Click Delete during error.", "HTTP 500", "Keeps item in UI and shows failure toast cleanly.", "Medium", "Medium"),
    ]
    for s in hist_specs:
        add("History & Scan Details", "Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 10. Saved Links, Security Alerts, Threat Radar (WEB-216 .. WEB-245) -> 30 cases
    ops_specs = [
        ("SavedLinksPage lists all bookmarked scans with custom title, category, URL & status", "User has bookmarks", "1. Open /saved.", "GET /api/saved", "Displays complete bookmarked metadata cleanly.", "High", "Medium"),
        ("Bookmarking scan with custom title & category stores values accurately in saved_links", "Scan completed", "1. Bookmark scan with title 'Official Bank' & category 'Finance'.", "custom_title & category", "Persists in MySQL and displays on SavedLinksPage.", "Medium", "Low"),
        ("Removing saved link on Website deletes bookmark cleanly on Android SavedLinksScreen", "Saved link present", "1. Click Remove on /saved.\n2. Verify Android Saved tab.", "DELETE /api/saved/{id}", "Bookmark removed cleanly on both platforms.", "Critical", "High"),
        ("Saving link on Android immediately appears on Website SavedLinksPage on reload", "Saved via Android app", "1. Save URL on Android.\n2. Reload /saved.", "Shared saved_links", "Identical scan card appears on /saved.", "Critical", "Critical"),
        ("Clicking saved item navigates to its /scans/{id} Scan Details breakdown", "Saved item exists", "1. Click saved link card.", "Scan ID", "Opens /scans/{id} cleanly.", "High", "Low"),
        ("SavedLinks filter/search (if present) or empty state displays clean CTA to Scanner", "User has 0 bookmarks", "1. Remove all bookmarks.\n2. Inspect /saved.", "0 rows", "Clean empty state renders gracefully.", "Medium", "Low"),
        ("AlertsPage (/alerts) displays real suspicious link alerts & info notices from MySQL", "User triggered phishing scan", "1. Open /alerts.", "GET /api/notifications", "Displays alert matching detected phishing URL.", "Critical", "High"),
        ("Clicking 'Mark Read' on single unread alert updates is_unread=0 in DB", "Unread alert exists", "1. Click Mark Read on alert.\n2. Reload /alerts.", "PUT /api/notifications/{id}/read", "Alert shifts from unread highlight to read style permanently.", "High", "Medium"),
        ("Clicking 'Mark All Read' marks every user alert as read cleanly", "2+ unread alerts", "1. Click Mark All Read.", "PUT /api/notifications/read-all", "Unread badge on Sidebar/Header drops to 0.", "High", "Medium"),
        ("Clicking 'Clear Notifications' removes alerts cleanly for authenticated user only", "Alerts present", "1. Click Clear All.\n2. Verify User B alerts untouched.", "DELETE /api/notifications", "User A alerts cleared; User B isolated.", "High", "High"),
        ("Suspicious scan executed on Android immediately creates synchronized alert visible on Website /alerts", "Android scans phishing URL", "1. Scan phishing link via mobile endpoint.\n2. Reload Web /alerts.", "Cross-device alert sync", "New alert appears in Web Security Alerts with identical title & message.", "Critical", "High"),
        ("AlertsPage distinguishes ALERT vs INFO vs TIP visual severity badges clearly", "Seeded mixed alerts", "1. Inspect icon & color per type on /alerts.", "type column", "ALERT shows threat badge; INFO/TIP show distinct accents.", "Low", "Low"),
        ("RadarPage (/radar) renders real aggregated threat statistics & top suspicious domains", "User has suspicious scans", "1. Open /radar.", "User scan aggregation", "Renders real risky TLD, HTTP vs HTTPS, & flagged domain patterns.", "High", "Medium"),
        ("RadarPage never shows fabricated mock attacks when user scan table is empty", "0-scan fresh user", "1. Login new account.\n2. Open /radar.", "Empty DB", "Displays 0 detected threats / clean baseline state honestly.", "High", "High"),
        ("Duplicate threat scan prevents redundant duplicate alert noise if policy requires or timestamps clearly", "Re-scan same scam URL", "1. Inspect Notification creation pattern.", "Notification records", "No broken duplicate IDs; renders cleanly chronologically.", "Medium", "Low"),
        ("Removing saved link deletes ONLY from saved_links while keeping original scan in /history", "Scan saved & in History", "1. Unsave on /saved.\n2. Check /history.", "Bookmark isolation", "Bookmark deleted while historical scan remains preserved.", "High", "High"),
        ("Re-bookmarking previously removed scan succeeds cleanly without duplicate-key 500 error", "Bookmark deleted then re-added", "1. Remove bookmark.\n2. Click Save again on same scan.", "uk_user_scan unique key", "Re-inserts cleanly with HTTP 200/201.", "High", "Medium"),
        ("Alerts unread count badge updates live in AppLayout navigation after marking read", "Unread alerts > 0", "1. Mark alert read on /alerts.\n2. Check Sidebar badge.", "Nav unread counter", "Counter updates cleanly without full page refresh.", "Medium", "Low"),
        ("XSS inside custom bookmark title escapes safely in React JSX on /saved", "Bookmark saved with `<script>alert(1)</script>`", "1. Save custom title `<script>alert(1)</script>`.\n2. Open /saved.", "XSS payload", "Displays literally encoded string without alert execution.", "Critical", "Critical"),
        ("SavedLinks card displays whether underlying URL is HTTPS or unencrypted HTTP", "Mixed HTTPS & HTTP bookmarks", "1. Open /saved.", "isHttps boolean", "Accurate lock/unlock SSL indicator per bookmark.", "Low", "Low"),
        ("RadarPage allows quick jump from flagged suspicious domain into /scans/{id} or /scanner", "Suspicious domain listed on /radar", "1. Click Inspect/Analyze action on Radar.", "Link navigation", "Navigates directly to detailed scan or prefilled scanner.", "Medium", "Low"),
        ("Threat Radar filters or visualizes HTTP unencrypted exposure percentage accurately", "4 HTTP & 6 HTTPS scans", "1. Verify HTTP percentage readout on /radar.", "Computed ratio", "Calculates exact 40% HTTP ratio truthfully.", "Medium", "Low"),
        ("Deleting scan in /history also cleans its corresponding entry from Threat Radar calculations", "Delete last suspicious scan", "1. Delete suspicious scan.\n2. Open /radar.", "Recalculated metrics", "Radar updates accurately reflecting deleted scan.", "Medium", "Low"),
        ("SavedLinks gracefully displays fallback title when custom_title is NULL", "Bookmark without custom_title", "1. Save link via quick toggle.\n2. Open /saved.", "NULL custom_title", "Displays domain/URL cleanly instead of 'null' string.", "Medium", "Low"),
        ("Alerts pagination/scroll handles 50+ alerts cleanly on /alerts", "50 alerts inserted for test user", "1. Open /alerts.\n2. Scroll list.", "50 rows", "Renders cleanly without layout lag.", "Low", "Low"),
        ("Attempting to DELETE another user's saved bookmark returns 403/404", "User A bookmark id", "1. User B triggers DELETE /api/saved/{idA}.", "Cross-user ID", "Refused cleanly; User A bookmark remains intact.", "Critical", "Critical"),
        ("Radar responsive chart/grid adjusts cleanly on 375px mobile web viewport", "/radar at 375px", "1. Resize browser to 375px.", "Responsive grid", "Zero clipped labels or overlapping SVG elements.", "Medium", "Low"),
        ("SavedLinks loading skeleton displays cleanly during slow API call", "Slow /api/saved response", "1. Open /saved on throttled network.", "Throttled XHR", "Clean skeleton loader transitions smoothly to cards.", "Low", "Low"),
        ("Alerts Clear action asks confirmation before deleting all notifications", "/alerts with alerts", "1. Click Clear All.\n2. Cancel dialog.", "Confirm guard", "Preserves notifications when cancelled.", "Medium", "Low"),
        ("Threat Radar dark mode chart colors maintain WCAG readable contrast", "/radar dark theme", "1. Toggle dark theme on /radar.", "Dark mode palette", "Gridlines, axes, and labels remain crisp and legible.", "Low", "Low"),
    ]
    for s in ops_specs:
        add("Saved Links, Alerts & Radar", "Functional & Sync", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 11. Reports, Tips, Learning, FAQs, Weekly Report (WEB-246 .. WEB-270) -> 25 cases
    report_edu_specs = [
        ("ReportsPage submits Phishing/Malware/Scam/Lookalike report & appends to My Reports", "/reports open", "1. Fill external URL, choose category 'Phishing', write description.\n2. Click Submit Threat Report.", "POST /api/reports", "HTTP 201 'Submitted'; appears immediately in My Reports list with Report ID.", "Critical", "High"),
        ("ReportsPage threat categories match expected set (Phishing, Malware, Scam/Fraud, Lookalike Domain)", "/reports open", "1. Inspect category selector options.", "4 categories", "All expected threat categories selectable and persisted cleanly.", "Medium", "Low"),
        ("ReportsPage validates empty URL cleanly before API call", "/reports open", "1. Click Submit Threat Report with empty URL.", "''", "Validation notice prevents empty submission.", "High", "Medium"),
        ("ReportsPage blocks duplicate active report for exact same URL cleanly (409)", "Already reported URL", "1. Submit duplicate URL.\n2. Check toast/error.", "Duplicate URL", "Returns HTTP 409 'already reported this URL (Status: Submitted)' cleanly.", "High", "Medium"),
        ("ReportsPage blocks internal/loopback SSRF URL cleanly", "/reports open", "1. Enter http://127.0.0.1/test and submit.", "Loopback IP", "Rejects with 'valid HTTP/HTTPS web URL with a public domain'.", "High", "High"),
        ("ReportsPage verification timeline indicator reflects Submitted/Under Review/Confirmed status", "Submitted report present", "1. Inspect My Reports card timeline.", "status='Submitted'", "Timeline highlights current stage clearly.", "Medium", "Low"),
        ("Report submitted on Android ReportLinkScreen immediately appears in Website My Reports", "Report submitted via Android", "1. Submit on mobile.\n2. Reload Web /reports.", "Shared security_reports", "Synchronized cleanly under same user account.", "High", "High"),
        ("TipsPage (/tips) fetches and renders all 5 seeded Security Tips from MySQL", "Authenticated on Web", "1. Open /tips.", "GET /api/tips", "Displays all 5 tips cleanly with overview, indicators, and best practices.", "Medium", "Low"),
        ("TipsPage search/detail inspection shows crisp readable security best-practice cards", "/tips open", "1. Expand/select tip 'Suspicious SMS Messages'.", "Tip #3", "Indicators & Best Practices render cleanly with proper line breaks.", "Low", "Low"),
        ("LearningPage (/learning) loads all 4 educational articles from /api/learning", "Authenticated on Web", "1. Open /learning.", "GET /api/learning", "Displays cards & reader modal/pane cleanly.", "Medium", "Low"),
        ("LearningPage category filter separates Basics, Security, Advanced, Safety articles", "/learning open", "1. Click category filter tabs.", "4 categories", "Filters learning articles cleanly.", "Low", "Low"),
        ("FaqsPage (/faqs) expands & collapses seeded FAQ items cleanly", "Authenticated on Web", "1. Visit /faqs.\n2. Click each question.", "5 FAQ items", "Accordions toggle cleanly displaying crisp answers.", "Medium", "Low"),
        ("WeeklyReportPage (/weekly-report) aggregates actual 7-day scan telemetry from DB", "Scans created today", "1. Visit /weekly-report.", "7-day query", "Displays accurate 7-day Safe vs Threat ratios and insights.", "High", "Medium"),
        ("WeeklyReportPage handles zero scans gracefully with neutral empty report banner", "0-scan user", "1. Open /weekly-report.", "0 scans", "No division-by-zero NaN values or blank chart crash.", "High", "Medium"),
        ("Report submission form clears inputs smoothly after successful HTTP 201", "Valid report submitted", "1. Submit report.\n2. Inspect URL & Description boxes.", "Post-submit reset", "Clears fields ready for next submission cleanly.", "Medium", "Low"),
        ("Submitting 16th report within 1 hour triggers rate limit 429 cleanly", "15 active test reports for user", "1. Submit 16th report (API test harness).", "Rate limit 15/hr", "API enforces HTTP 429 rate-limit response cleanly.", "High", "Medium"),
        ("XSS payload in Report description renders as escaped plain text in My Reports", "Report submitted with `<svg onload=alert(1)>`", "1. Submit report.\n2. View My Reports.", "XSS text", "Escaped safely in React JSX without popup execution.", "Critical", "Critical"),
        ("URL missing scheme in Report input auto-normalizes cleanly (phish-demo.xyz)", "/reports open", "1. Enter 'phish-demo.xyz' and submit.", "Bare domain", "Backend validates public domain and stores normalized URL.", "Medium", "Low"),
        ("Long description in My Reports wraps properly on desktop & mobile widths", "600-char description", "1. Submit & inspect My Reports card at 375px.", "Long string", "Wraps cleanly inside container margins.", "Low", "Low"),
        ("TipsPage/LearningPage/FAQs remain responsive in both Light and Dark mode", "/tips, /learning, /faqs", "1. Toggle theme across pages.", "Theme CSS", "Consistent card contrast & readability preserved.", "Low", "Low"),
        ("Unauthenticated direct curl/fetch to /api/faqs returns 200 public FAQ list safely", "No auth token", "1. GET /linksafe_api/api/faqs.", "Public read endpoint", "Returns 200 OK public FAQ items without leaking private user rows.", "Medium", "Low"),
        ("Learning article code-block/example URL stays plain text (never auto-clickable external link)", "Article #3 'login.bank.com.attacker.xyz'", "1. Inspect article content.", "Illustrative bad domain", "Example bad URL does not lure accidental user click.", "Medium", "Medium"),
        ("Reports My Reports list sorts newest submission at top", "Multiple reports submitted", "1. Submit Report 1 then Report 2.\n2. Inspect order.", "Two reports", "Report 2 appears first.", "Medium", "Low"),
        ("Weekly Report breakdown distinguishes Message Scanner vs Web Scanner vs Incoming sources", "Scans from multiple sources", "1. Open /weekly-report.", "Source distribution", "Accurately counts sources without inventing entries.", "Medium", "Low"),
        ("Reports API failure restores Submit button cleanly for retry", "Simulate API error on POST /api/reports", "1. Submit report during error.", "HTTP 500", "Unlocks button and shows readable error toast.", "Medium", "Low"),
    ]
    for s in report_edu_specs:
        add("Reports, Content & Analytics", "Functional", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    # 12. Settings, Profile, Theme, Cross-Browser, Responsive, A11y & Errors (WEB-271 .. WEB-300) -> 30 cases
    sys_specs = [
        ("SettingsPage loads current user profile & settings from /api/profile and /api/settings", "Logged in", "1. Open /settings.", "GET /profile & /settings", "Displays current Name, Email, Notifications, Clipboard, Dark Mode switches cleanly.", "High", "High"),
        ("Updating user Name on SettingsPage persists across reload and Android EditProfile", "/settings open", "1. Change Name.\n2. Save.\n3. Reload & verify Android.", "PUT /api/profile", "Updated Name synced via MySQL to Web Topbar & Mobile.", "High", "High"),
        ("Updating profile email to another registered user's email returns clear 409 conflict error", "Two registered users", "1. Submit User B's email in User A Profile.\n2. Save.", "PUT /api/profile", "Rejects cleanly with HTTP 409 without overwriting User A email.", "High", "High"),
        ("Toggling Dark Mode on SettingsPage or Topbar Theme Switch updates theme immediately", "/settings & Topbar", "1. Click Theme Toggle.\n2. Reload browser.", "ThemeContext + API", "Theme toggles cleanly between Light & Dark and persists.", "High", "Medium"),
        ("Toggling Notifications Enabled updates user_settings in MySQL cleanly", "/settings open", "1. Flip Notifications toggle.\n2. Reload /settings.", "PUT /api/settings", "Toggle state persists accurately across reloads.", "High", "Medium"),
        ("Toggling Auto-Scan Clipboard persists in MySQL user_settings cleanly", "/settings open", "1. Flip Auto-Scan toggle.\n2. Refresh.", "PUT /api/settings", "Toggle state persists cleanly.", "Medium", "Low"),
        ("Settings Password / Account Security navigation links cleanly without dead buttons", "/settings open", "1. Click Password Change / Recovery shortcut if present.", "Settings actions", "Routes cleanly without dead href='#' links.", "Medium", "Low"),
        ("Sidebar collapse/expand toggle adapts layout cleanly and frees workspace width", "Desktop viewport 1280px", "1. Click Sidebar collapse icon.\n2. Inspect main container.", "Collapsible sidebar", "Sidebar smoothly narrows to icon-only rail; tooltips stay accessible.", "Medium", "Low"),
        ("Mobile hamburger drawer menu opens & closes cleanly on <768px viewports", "Viewport 375x812", "1. Click mobile menu button.\n2. Select /scanner.", "Drawer menu", "Opens cleanly, navigates to /scanner, and auto-closes drawer.", "Critical", "High"),
        ("Desktop responsiveness check (1440x900) renders clean spacing with zero horizontal overflow", "1440x900", "1. Visit all main pages.\n2. Assert document.documentElement.scrollWidth <= innerWidth.", "1440px", "Zero horizontal overflow across all pages.", "High", "Medium"),
        ("Tablet responsiveness check (768x1024) maintains usable grid & navigation", "768x1024", "1. Visit Dashboard, Scanner, History, Incoming.", "768px", "No colliding controls or cut-off buttons.", "High", "Medium"),
        ("Mobile web responsiveness check (375x812) keeps all interactive buttons within viewport", "375x812", "1. Visit Login, Dashboard, Scanner, History, Saved, Alerts, Reports.", "375px", "Scrolls vertically only; zero horizontal overflow.", "Critical", "High"),
        ("Cross-browser parity: Chromium headless & Edge render Scanner & Dashboard identically", "Playwright Chromium/Edge", "1. Run core smoke specs across Chromium & Edge.", "Multi-browser", "Layout and API flows succeed cleanly on both engines.", "High", "Medium"),
        ("Cross-browser parity: Firefox renders Tailwind grids, SVG icons & Axios calls cleanly", "Playwright Firefox project", "1. Execute core smoke spec in Firefox.", "Firefox browser", "Zero CSS layout breakage or CORS failure.", "Medium", "Medium"),
        ("Keyboard accessibility: Skip/focus navigation moves logically across Sidebar links", "Any protected page", "1. Press Tab repeatedly through sidebar & page controls.", "Focus rings", "Visible focus ring and logical DOM sequence without keyboard traps.", "High", "Medium"),
        ("ARIA accessibility check: Buttons, Icon-only actions & Form inputs have accessible names", "Login, Scanner, Sidebar", "1. Audit accessible labels via Playwright getByRole.", "WCAG A/AA labels", "Interactive buttons expose valid text or aria-label.", "High", "Medium"),
        ("Color contrast audit on Safe (Green), Warning (Amber), Suspicious (Red) badges", "Dashboard, Scanner Result, History", "1. Inspect Light and Dark theme badge contrast.", "Tailwind status badges", "Text stays legible against badge background in both themes.", "Medium", "Medium"),
        ("Image/Icon assets check: No broken `<img>` or 404 font/icon assets across all routes", "Every page loaded", "1. Monitor network responses >= 400 for static assets.", "Static resource check", "Zero 404 favicon/image/CSS/JS asset requests.", "High", "Medium"),
        ("Slow network resilience: Rapid page switching mid-fetch cancels or ignores stale state cleanly", "Quick click Dashboard -> Scanner -> History", "1. Navigate quickly before API completes.", "React unmount guard", "No 'Cannot update unmounted component' console warnings or stale toast confusion.", "Medium", "Medium"),
        ("PHP Backend down: Website shows graceful API unreachable toast rather than blank crash", "Apache stopped temporarily", "1. Click Scan Now or Refresh.\n2. Inspect UI.", "ECONNREFUSED", "Readable message shown cleanly; React root remains mounted.", "Critical", "High"),
        ("Toast notifications auto-dismiss cleanly and stack without covering modal CTAs", "Trigger multiple actions quickly", "1. Save & unsave twice quickly.", "ToastContext", "Toasts dismiss automatically after timeout or close click.", "Low", "Low"),
        ("Topbar Backend Status badge switches visibly if backend/FastAPI goes offline", "Stop FastAPI, reload status", "1. Inspect backend status pill.", "/api/intel/status", "Indicates degraded/offline ML service honestly.", "Medium", "Medium"),
        ("Settings rejects blank Name or malformed Email cleanly", "/settings open", "1. Clear Name box.\n2. Click Save Profile.", "Empty name", "Blocks submit cleanly with validation warning.", "High", "Medium"),
        ("Settings Clear Scan History action removes scans cleanly after confirmation", "User triggers Clear History", "1. Confirm clear.\n2. Visit /history & /dashboard.", "DELETE /api/scans", "All scans cleared & Dashboard resets cleanly.", "High", "High"),
        ("LocalStorage corruption recovery: malformed JSON in `linksafe_auth_user` resets gracefully", "Set invalid JSON string in localStorage", "1. Reload page.", "Corrupted JSON", "`tokenStorage.getUser()` catches parse error and routes cleanly to /login.", "High", "High"),
        ("Print CSS / Ctrl+P preview on /weekly-report renders crisp white-background report", "/weekly-report", "1. Emulate print media in Playwright.", "media='print'", "Key metrics remain legible.", "Low", "Low"),
        ("Copy/Clipboard feedback for Long URLs on /scans/{id} succeeds cleanly", "/scans/{id} open", "1. Click Copy URL button if present.", "Clipboard write", "Copies URL cleanly without navigating to it.", "Medium", "Low"),
        ("Rate-limited endpoint response (429) parses retry message cleanly via extractApiError", "Triggered 429 JSON error", "1. Trigger 429 error response.", "extractApiError", "Displays exact message from response JSON cleanly.", "Medium", "Low"),
        ("Verify website & backend sync end-to-end under simultaneous Android + Web edits", "Same account logged on both", "1. Scan on Web, Save on Android, Delete on Web, Verify Android.", "E2E parity test", "Database reflects authoritative state with zero stale corruption.", "Critical", "Critical"),
        ("TypeScript strict check (`tsc --noEmit`) passes cleanly across entire website QA suite", "testing/website", "1. Run npm run typecheck inside testing/website.", "Playwright TS specs", "0 TypeScript errors across Page Objects and Specs.", "High", "Medium"),
    ]
    for s in sys_specs:
        add("Settings, Layout, A11y & Resilience", "UI / Compatibility / E2E", s[0], s[1], s[2], s[3], s[4], s[5], s[6])

    assert len(cases) == 300, f"Expected 300 website cases, got {len(cases)}"
    return cases
