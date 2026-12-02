<?php
/**
 * UserSettings Model
 * LinkSafe AI Backend
 */

require_once __DIR__ . '/../config/database.php';

class UserSettings {
    public static function getByUser(int $userId): array {
        $pdo = Database::getConnection();
        $stmt = $pdo->prepare("SELECT notifications_enabled, auto_scan_clipboard, dark_mode_enabled FROM user_settings WHERE user_id = :uid LIMIT 1");
        $stmt->execute([':uid' => $userId]);
        $row = $stmt->fetch();
        return $row ?: [
            'notifications_enabled' => 1,
            'auto_scan_clipboard'   => 0,
            'dark_mode_enabled'     => 0
        ];
    }

    public static function update(int $userId, ?bool $notifications, ?bool $autoScan, ?bool $darkMode): array {
        $pdo = Database::getConnection();

        $n = $notifications !== null ? ($notifications ? 1 : 0) : null;
        $a = $autoScan !== null ? ($autoScan ? 1 : 0) : null;
        $d = $darkMode !== null ? ($darkMode ? 1 : 0) : null;

        $stmt = $pdo->prepare("
            INSERT INTO user_settings (user_id, notifications_enabled, auto_scan_clipboard, dark_mode_enabled)
            VALUES (:uid, COALESCE(:n, 1), COALESCE(:a, 0), COALESCE(:d, 0))
            ON DUPLICATE KEY UPDATE
                notifications_enabled = COALESCE(:n_up, notifications_enabled),
                auto_scan_clipboard   = COALESCE(:a_up, auto_scan_clipboard),
                dark_mode_enabled     = COALESCE(:d_up, dark_mode_enabled)
        ");

        $stmt->execute([
            ':uid'  => $userId,
            ':n'    => $n,
            ':a'    => $a,
            ':d'    => $d,
            ':n_up' => $n,
            ':a_up' => $a,
            ':d_up' => $d
        ]);

        return self::getByUser($userId);
    }
}

