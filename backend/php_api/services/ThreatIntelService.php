<?php
/**
 * Threat Intelligence Orchestrator
 * LinkSafe AI Backend
 * 
 * Aggregates multi-vendor intelligence (Google Safe Browsing, VirusTotal,
 * Python Linear SVM ONNX microservice, DNS reputation, and Heuristic evaluation)
 * into a single unified verdict.
 */

require_once __DIR__ . '/GoogleSafeBrowsingService.php';
require_once __DIR__ . '/VirusTotalService.php';
require_once __DIR__ . '/PythonMlService.php';
require_once __DIR__ . '/WhoisDnsService.php';

class ThreatIntelService {
    private GoogleSafeBrowsingService $gsb;
    private VirusTotalService $vt;
    private PythonMlService $ml;
    private WhoisDnsService $dns;
    private array $config;

    public function __construct(?array $config = null) {
        if ($config === null) {
            $configFile = __DIR__ . '/../config/threat_intel.php';
            $config = file_exists($configFile) ? require $configFile : [];
        }
        $this->config = $config;

        $this->gsb = new GoogleSafeBrowsingService($config['google_safe_browsing'] ?? []);
        $this->vt  = new VirusTotalService($config['virustotal'] ?? []);
        $this->ml  = new PythonMlService($config['python_ml'] ?? []);
        $this->dns = new WhoisDnsService($config['dns_reputation'] ?? []);
    }

    /**
     * Returns an overview of which threat intel connectors are active
     */
    public function getEngineStatuses(): array {
        return [
            'google_safe_browsing' => [
                'configured' => $this->gsb->isAvailable(),
                'engine'     => 'Google Safe Browsing API v4'
            ],
            'virustotal' => [
                'configured' => $this->vt->isAvailable(),
                'engine'     => 'VirusTotal v3 Multi-AV Engine'
            ],
            'python_ml' => [
                'configured' => $this->ml->isAvailable(),
                'engine'     => 'Linear SVM ONNX Microservice (pirocheto/phishing-url-detection)'
            ],
            'dns_reputation' => [
                'configured' => true,
                'engine'     => 'DNS & Host Infrastructure Inspector'
            ],
            'heuristics' => [
                'configured' => true,
                'engine'     => 'LinkSafe Heuristic Rule & Structural Engine'
            ]
        ];
    }

    /**
     * Scans URL across all enabled connectors
     */
    public function scan(string $url, string $domain, bool $isHttps, array $features): ?array {
        // 1. Google Safe Browsing Check (Top priority if key is supplied)
        if ($this->gsb->isAvailable()) {
            $gsbResult = $this->gsb->inspect($url);
            if ($gsbResult !== null && $gsbResult['flagged']) {
                return $gsbResult;
            }
        }

        // 2. VirusTotal Multi-AV Check (Second priority if key is supplied)
        if ($this->vt->isAvailable()) {
            $vtResult = $this->vt->inspect($url);
            if ($vtResult !== null && $vtResult['flagged']) {
                return $vtResult;
            }
        }

        // 3. Primary Pre-trained ONNX Model (Linear SVM pirocheto/phishing-url-detection)
        if ($this->ml->isAvailable()) {
            $mlResult = $this->ml->predict($url);
            if ($mlResult !== null) {
                return $mlResult;
            }
        }

        // 4. DNS Check
        $dnsResult = $this->dns->inspectDomain($domain);
        if (!$dnsResult['has_dns'] && !empty($dnsResult['warnings'])) {
            return [
                'flagged'          => true,
                'status'           => 'Suspicious',
                'prediction'       => 'phishing',
                'risk_score'       => 0.89,
                'confidence'       => 0.95,
                'detection_method' => 'DNS Verification Failure',
                'explanation'      => implode('. ', $dnsResult['warnings']) . '.'
            ];
        }

        return null;
    }
}
