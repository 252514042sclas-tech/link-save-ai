<?php
/**
 * VirusTotal API v3 Connector
 * LinkSafe AI Backend
 */

class VirusTotalService {
    private string $apiKey;
    private string $endpoint;
    private float $timeout;
    private bool $enabled;

    public function __construct(array $config) {
        $this->apiKey   = trim($config['api_key'] ?? '');
        $this->endpoint = rtrim($config['endpoint'] ?? 'https://www.virustotal.com/api/v3/urls', '/');
        $this->timeout  = (float)($config['timeout'] ?? 2.5);
        $this->enabled  = (bool)($config['enabled'] ?? true) && !empty($this->apiKey);
    }

    public function isAvailable(): bool {
        return $this->enabled && !empty($this->apiKey);
    }

    /**
     * Inspects a URL using VirusTotal v3 URL intelligence API
     */
    public function inspect(string $url): ?array {
        if (!$this->isAvailable()) {
            return null;
        }

        // VirusTotal URL ID is base64 without padding (URL-safe)
        $urlId = rtrim(strtr(base64_encode($url), '+/', '-_'), '=');
        $requestUrl = $this->endpoint . '/' . $urlId;

        $ch = curl_init($requestUrl);
        if ($ch === false) {
            return null;
        }

        curl_setopt_array($ch, [
            CURLOPT_HTTPGET        => true,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_HTTPHEADER     => [
                'x-apikey: ' . $this->apiKey,
                'Accept: application/json'
            ],
            CURLOPT_TIMEOUT_MS     => (int)($this->timeout * 1000),
            CURLOPT_CONNECTTIMEOUT_MS => 900,
            CURLOPT_SSL_VERIFYPEER => true
        ]);

        $response = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && !empty($response)) {
            $data = json_decode($response, true);
            $stats = $data['data']['attributes']['last_analysis_stats'] ?? null;
            if ($stats) {
                $malicious = (int)($stats['malicious'] ?? 0);
                $suspicious = (int)($stats['suspicious'] ?? 0);
                $harmless = (int)($stats['harmless'] ?? 0);

                if ($malicious > 0 || $suspicious >= 2) {
                    return [
                        'flagged'          => true,
                        'status'           => 'Suspicious',
                        'risk_score'       => round(min(0.99, 0.50 + ($malicious * 0.15)), 2),
                        'confidence'       => 0.98,
                        'detection_method' => 'VirusTotal Multi-AV v3',
                        'malicious_count'  => $malicious,
                        'suspicious_count' => $suspicious,
                        'explanation'      => "Detected by $malicious security engine(s) on VirusTotal as malicious."
                    ];
                } elseif ($harmless > 5 && $malicious === 0) {
                    return [
                        'flagged'          => false,
                        'status'           => 'Safe',
                        'risk_score'       => 0.04,
                        'confidence'       => 0.95,
                        'detection_method' => 'VirusTotal Multi-AV v3',
                        'explanation'      => "Cleared by $harmless antivirus engines on VirusTotal."
                    ];
                }
            }
        }

        return null;
    }
}

