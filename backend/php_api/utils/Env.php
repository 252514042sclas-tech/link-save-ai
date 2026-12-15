<?php
/**
 * Simple Environment Variable Loader (.env)
 * LinkSafe AI Backend
 * 
 * Securely loads environment configurations from .env files without external dependencies.
 * Ensures credentials remain isolated from version control.
 */

class Env {
    private static bool $loaded = false;

    public static function load(): void {
        if (self::$loaded) {
            return;
        }
        self::$loaded = true;

        $resolvedDir = realpath(__DIR__) ?: __DIR__;
        $candidateFiles = [
            dirname($resolvedDir, 2) . '/.env',
            dirname($resolvedDir, 1) . '/.env',
            __DIR__ . '/../../.env',
            __DIR__ . '/../.env',
            dirname(__DIR__, 2) . '/.env'
        ];

        foreach ($candidateFiles as $file) {
            if (file_exists($file) && is_readable($file)) {
                $lines = file($file, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
                if (!empty($lines)) {
                    $lines[0] = preg_replace('/^\xEF\xBB\xBF/', '', $lines[0]);
                }
                foreach ($lines as $line) {
                    $line = trim($line);
                    if ($line === '' || str_starts_with($line, '#')) {
                        continue;
                    }

                    if (str_contains($line, '=')) {
                        list($key, $val) = explode('=', $line, 2);
                        $key = trim($key);
                        $val = trim($val);

                        // Strip enclosing quotes if present
                        if ((str_starts_with($val, '"') && str_ends_with($val, '"')) ||
                            (str_starts_with($val, "'") && str_ends_with($val, "'"))) {
                            $val = substr($val, 1, -1);
                        }

                        // Set into environment if not already defined
                        if (getenv($key) === false) {
                            putenv("{$key}={$val}");
                            $_ENV[$key] = $val;
                            $_SERVER[$key] = $val;
                        }
                    }
                }
                break;
            }
        }
    }

    public static function get(string $key, mixed $default = null): mixed {
        self::load();
        $val = getenv($key);
        if ($val === false) {
            $val = $_ENV[$key] ?? $_SERVER[$key] ?? $default;
        }
        return $val;
    }
}
