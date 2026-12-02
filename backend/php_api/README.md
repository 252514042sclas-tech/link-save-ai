# LinkSafe AI — PHP REST API Backend

## 1. Overview
The LinkSafe AI backend is a lightweight, high-performance REST API developed in PHP 8.2 with MySQL/MariaDB for Android phishing link detection, dashboard telemetry, and scan persistence.

## 2. Directory Structure
```
linksafe_api/
├── config/
│   ├── database.php        // PDO Singleton connection manager
│   └── cors.php            // Cross-Origin Resource Sharing handling
├── api/
│   ├── auth/               // Authentication endpoints (register, login, logout, me)
│   ├── dashboard/          // Aggregated statistics & recent activity
│   ├── scans/              // URL scanning, heuristic analysis & history
│   ├── history/            // Scan history alias
│   ├── saved/              // Bookmarks & saved link management
│   ├── profile/            // User profile retrieval & update
│   ├── settings/           // App settings persistence
│   └── reports/            // Community security reports
├── middleware/
│   └── auth_middleware.php // Bearer Token authentication filter
├── models/
│   ├── User.php            // User data model
│   ├── Scan.php            // Scan records model
│   ├── SavedLink.php       // Bookmarks model
│   ├── UserSettings.php    // User preferences model
│   └── SecurityReport.php  // Phishing reports model
├── services/
│   ├── url_analyzer.php    // Deep heuristic inspection & ML bridge
│   └── response_helper.php // Standardized JSON envelope { success, data, error }
├── utils/
│   ├── validator.php       // Input sanitization & regex validation
│   └── security.php        // Password hashing & token generation
├── index.php               // Front Controller & Central Router
└── .htaccess               // URL rewriting configuration
```

## 3. Database
- **Name**: `linksafe_ai`
- **Tables**: `users`, `scans`, `saved_links`, `user_settings`, `security_reports`
- **Engine**: InnoDB with foreign key referential integrity (`ON DELETE CASCADE` / `ON DELETE SET NULL`).

## 4. REST Endpoints Summary
| Endpoint | Method | Description |
|---|---|---|
| `/api/auth/register` | POST | User registration with `password_hash()` |
| `/api/auth/login` | POST | User login with `password_verify()` |
| `/api/auth/logout` | POST | Revoke active auth token |
| `/api/auth/me` | GET | Retrieve authenticated user details |
| `/api/dashboard` | GET | Aggregated threat counts & recent scans |
| `/api/scans` | POST | Scan URL with AI heuristics & persist |
| `/api/scans` | GET | Filterable scan history (`All`, `Safe`, `Suspicious`) |
| `/api/scans/{id}` | GET / DELETE | Retrieve or delete single scan |
| `/api/saved` | GET / POST | View bookmarks or toggle save link |
| `/api/profile` | GET / PUT | View or update user profile |
| `/api/settings` | GET / PUT | View or persist app preferences |
| `/api/reports` | POST | Submit community security reports |

