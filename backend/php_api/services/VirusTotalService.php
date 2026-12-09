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
            CURLOPT_HTTPGET           => true,
            CURLOPT_RETURNTRANSFER    => true,
            CURLOPT_FOLLOWLOCATION    => false,
            CURLOPT_HTTPHEADER        => [
                'x-apikey: ' . $this->apiKey,
                'Accept: application/json'
            ],
            CURLOPT_TIMEOUT_MS        => (int)($this->timeout * 1000),
            CURLOPT_CONNECTTIMEOUT_MS => 900,
            CURLOPT_SSL_VERIFYPEER    => true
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
                    $verdict = $malicious > 0 ? 'Malicious' : 'Suspicious';
                    $prediction = $malicious > 0 ? 'malicious' : 'phishing';
                    $reason = "Threat intelligence match found: Detected by $malicious malicious / $suspicious suspicious engine(s) on VirusTotal.";
                    return [
                        'flagged'               => true,
                        'status'                => $verdict,
                        'prediction'            => $prediction,
                        'risk_score'            => round(min(0.99, 0.55 + ($malicious * 0.15)), 2),
                        'confidence'            => 0.98,
                        'confidence_calibrated' => true,
                        'detection_method'      => 'VirusTotal Multi-AV v3',
                        'malicious_count'       => $malicious,
                        'suspicious_count'      => $suspicious,
                        'explanation'           => $reason,
                        'risk_indicators'       => [$reason],
                        'xai_reasons'           => [$reason]
                    ];
                } elseif ($harmless > 5 && $malicious === 0) {
                    return [
                        'flagged'               => false,
                        'status'                => 'Safe',
                        'prediction'            => 'legitimate',
                        'risk_score'            => 0.05,
                        'confidence'            => 0.95,
                        'confidence_calibrated' => true,
                        'detection_method'      => 'VirusTotal Multi-AV v3',
                        'explanation'           => "Available evidence ($harmless harmless security engine checks on VirusTotal) indicates low risk.",
                        'risk_indicators'       => [],
                        'xai_reasons'           => ["Cleared by $harmless engines on VirusTotal with 0 malicious detections"]
                    ];
                }
            }
        }

        return null;
    }
}

