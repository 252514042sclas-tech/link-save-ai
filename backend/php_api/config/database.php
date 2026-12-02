<?php
/**
 * Database Connection Manager (PDO Singleton)
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../utils/Env.php';

if (!ini_get('date.timezone')) {
    date_default_timezone_set('Asia/Kolkata');
} else {
    date_default_timezone_set('Asia/Kolkata');
}

class Database {
    private static ?PDO $instance = null;

    private const DB_HOST = '127.0.0.1';
    private const DB_PORT = '3306';
    private const DB_NAME = 'linksafe_ai';
    private const DB_USER = 'root';
    private const DB_PASS = 'root'; // Configured for local development environment

    public static function getConnection(): PDO {
        if (self::$instance === null) {
            Env::load();
            $host = Env::get('DB_HOST', self::DB_HOST);
            $port = Env::get('DB_PORT', self::DB_PORT);
            $dbname = Env::get('DB_NAME', self::DB_NAME);
            $user = Env::get('DB_USER', self::DB_USER);
            $pass = Env::get('DB_PASS', self::DB_PASS);

            $dsn = "mysql:host={$host};port={$port};dbname={$dbname};charset=utf8mb4";
            
            $options = [
                PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES   => false,
                PDO::MYSQL_ATTR_INIT_COMMAND => "SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci"
            ];

            try {
                self::$instance = new PDO($dsn, $user, $pass, $options);
            } catch (PDOException $e) {
                http_response_code(500);
                header('Content-Type: application/json; charset=UTF-8');
                echo json_encode([
                    'success' => false,
                    'message' => 'Database connection error',
                    'error'   => $e->getMessage()
                ]);
                exit(1);
            }
        }
        return self::$instance;
    }
}

