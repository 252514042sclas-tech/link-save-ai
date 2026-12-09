<?php
/**
 * Google Safe Browsing API v4 Connector
 * LinkSafe AI Backend
 */

class GoogleSafeBrowsingService {
    private string $apiKey;
    private string $endpoint;
    private float $timeout;
    private bool $enabled;

    public function __construct(array $config) {
        $this->apiKey   = trim($config['api_key'] ?? '');
        $this->endpoint = $config['endpoint'] ?? 'https://safebrowsing.googleapis.com/v4/threatMatches:find';
        $this->timeout  = (float)($config['timeout'] ?? 2.0);
        $this->enabled  = (bool)($config['enabled'] ?? true) && !empty($this->apiKey);
    }

    public function isAvailable(): bool {
        return $this->enabled && !empty($this->apiKey);
    }

    /**
     * Inspects a URL using Google Safe Browsing API
     * Returns array with threat details or null if no threat / service unavailable
     */
    public function inspect(string $url): ?array {
        if (!$this->isAvailable()) {
            return null;
        }

        $requestUrl = $this->endpoint . '?key=' . urlencode($this->apiKey);
        $payload = [
            'client' => [
                'clientId'      => 'linksafe-ai-android',
                'clientVersion' => '1.0.0'
            ],
            'threatInfo' => [
                'threatTypes'      => [
                    'MALWARE',
                    'SOCIAL_ENGINEERING',
                    'UNWANTED_SOFTWARE',
                    'POTENTIALLY_HARMFUL_APPLICATION'
                ],
                'platformTypes'    => ['ANY_PLATFORM'],
                'threatEntryTypes' => ['URL'],
                'threatEntries'    => [
                    ['url' => $url]
                ]
            ]
        ];

        $ch = curl_init($requestUrl);
        if ($ch === false) {
            return null;
        }

        curl_setopt_array($ch, [
            CURLOPT_POST              => true,
            CURLOPT_POSTFIELDS        => json_encode($payload),
            CURLOPT_RETURNTRANSFER    => true,
            CURLOPT_FOLLOWLOCATION    => false,
            CURLOPT_HTTPHEADER        => ['Content-Type: application/json'],
            CURLOPT_TIMEOUT_MS        => (int)($this->timeout * 1000),
            CURLOPT_CONNECTTIMEOUT_MS => 800,
            CURLOPT_SSL_VERIFYPEER    => true
        ]);

        $response = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && !empty($response)) {
            $data = json_decode($response, true);
            if (!empty($data['matches'])) {
                $match = $data['matches'][0];
                $threatType = $match['threatType'] ?? 'MALICIOUS';
                $reason = "Threat intelligence match found: Flagged by Google Safe Browsing ($threatType).";
                return [
                    'flagged'               => true,
                    'status'                => 'Malicious',
                    'prediction'            => 'malicious',
                    'risk_score'            => 0.98,
                    'confidence'            => 0.99,
                    'confidence_calibrated' => true,
                    'detection_method'      => 'Google Safe Browsing v4',
                    'threat_type'           => $threatType,
                    'explanation'           => $reason,
                    'risk_indicators'       => [$reason],
                    'xai_reasons'           => [$reason]
                ];
            }
            // No matches in threat database -> indicate low risk, never guarantee safe
            return [
                'flagged'               => false,
                'status'                => 'Safe',
                'prediction'            => 'legitimate',
                'risk_score'            => 0.05,
                'confidence'            => 0.95,
                'confidence_calibrated' => true,
                'detection_method'      => 'Google Safe Browsing v4',
                'explanation'           => 'Available threat intelligence checks found no active malware or social-engineering flags.',
                'risk_indicators'       => [],
                'xai_reasons'           => ['No active matches found in Google Safe Browsing threat feed']
            ];
        }

        return null; // Network issue or quota reached; defer to fallback
    }
}

