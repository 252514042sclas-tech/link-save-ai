<?php
/**
 * Input Validator Utility
 * LinkSafe AI Backend
 */

class Validator {
    public static function email(string $email): bool {
        return (bool)filter_var(trim($email), FILTER_VALIDATE_EMAIL);
    }

    public static function url(string $url): bool {
        $trimmed = trim($url);
        if (empty($trimmed)) return false;
        if (!preg_match('#^https?://#i', $trimmed)) {
            $trimmed = 'https://' . $trimmed;
        }
        return (bool)filter_var($trimmed, FILTER_VALIDATE_URL);
    }

    public static function sanitize(string $input): string {
        return htmlspecialchars(strip_tags(trim($input)), ENT_QUOTES, 'UTF-8');
    }

    /**
     * Validates strong password according to LinkSafe AI cybersecurity guidelines:
     * 1. Minimum 8 characters
     * 2. At least one uppercase letter (A-Z)
     * 3. At least one lowercase letter (a-z)
     * 4. At least one number (0-9)
     * 5. At least one special character (!@#$%^&*?_-)
     */
    public static function isStrongPassword(string $password, array &$errors = []): bool {
        $errors = [];
        if (strlen($password) < 8) {
            $errors[] = "Password must contain at least 8 characters.";
        }
        if (!preg_match('/[A-Z]/', $password)) {
            $errors[] = "Password must contain at least one uppercase letter (A-Z).";
        }
        if (!preg_match('/[a-z]/', $password)) {
            $errors[] = "Password must contain at least one lowercase letter (a-z).";
        }
        if (!preg_match('/[0-9]/', $password)) {
            $errors[] = "Password must contain at least one number (0-9).";
        }
        if (!preg_match('/[!@#$%^&*?_\-]/', $password)) {
            $errors[] = "Password must contain at least one special character (!@#$%^&*?_-).";
        }
        return empty($errors);
    }
}
