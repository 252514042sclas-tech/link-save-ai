<?php
/**
 * Threat Intelligence Orchestrator
 * LinkSafe AI Backend
 *
 * Aggregates multi-vendor intelligence (Google Safe Browsing, VirusTotal,
 * Python Linear SVM ONNX microservice, passive DNS SSRF inspection, and Heuristic rules)
 * into a unified 4-tier verdict: Safe, Suspicious, Malicious, or Unable to Verify.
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
                'engine'     => 'Passive DNS & SSRF Inspector'
            ],
            'heuristics' => [
                'configured' => true,
                'engine'     => 'LinkSafe Unusual URL & XAI Engine'
            ]
        ];
    }

    public function scan(string $url, string $domain, bool $isHttps, array $features): ?array {
        // Never query external services for .onion addresses
        if (str_ends_with(strtolower($domain), '.onion')) {
            return null;
        }

        // 0. Passive DNS SSRF resolution check (blocks domains resolving to internal/loopback IPs)
        $dnsResult = $this->dns->inspectDomain($domain);
        if (!empty($dnsResult['resolves_private_ip'])) {
            $reason = $dnsResult['warnings'][0] ?? "Domain resolves to a private/loopback IP address (SSRF blocked).";
            return [
                'flagged'               => true,
                'status'                => 'Suspicious',
                'prediction'            => 'phishing',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'SSRF & DNS Private-IP Guard',
                'explanation'           => $reason,
                'risk_indicators'       => $dnsResult['warnings'],
                'xai_reasons'           => $dnsResult['warnings']
            ];
        }

        $intelChecked = ($this->gsb->isAvailable() || $this->vt->isAvailable());

        // 1. Google Safe Browsing (Confirmed Threat Intel -> Malicious)
        if ($this->gsb->isAvailable()) {
            $gsbResult = $this->gsb->inspect($url);
            if ($gsbResult !== null && !empty($gsbResult['flagged'])) {
                $gsbResult['threat_intel_checked'] = true;
                return $gsbResult;
            }
        }

        // 2. VirusTotal Multi-AV (Confirmed Threat Intel -> Malicious / Suspicious)
        if ($this->vt->isAvailable()) {
            $vtResult = $this->vt->inspect($url);
            if ($vtResult !== null && !empty($vtResult['flagged'])) {
                $vtResult['threat_intel_checked'] = true;
                return $vtResult;
            }
        }

        // 3. Primary Pre-trained Linear SVM ONNX Microservice
        if ($this->ml->isAvailable()) {
            $mlResult = $this->ml->predict($url);
            if ($mlResult !== null) {
                $mlResult['threat_intel_checked'] = $intelChecked;
                // If domain has no active DNS records (unregistered/inaccessible) and ML score is only moderate (<85%),
                // avoid treating unresolvable unknown domains as confirmed suspicious solely from DNS failure + borderline ML.
                if (
                    empty($dnsResult['has_dns']) &&
                    ($mlResult['status'] ?? '') === 'Suspicious' &&
                    (($mlResult['confidence'] ?? 0.0) < 0.85)
                ) {
                    $combinedXai = array_values(array_unique(array_merge(
                        $dnsResult['warnings'],
                        $mlResult['xai_reasons'] ?? []
                    )));
                    return [
                        'flagged'               => false,
                        'status'                => 'Unable to Verify',
                        'prediction'            => 'unknown',
                        'risk_score'            => null,
                        'confidence'            => $mlResult['confidence'],
                        'confidence_calibrated' => !empty($mlResult['confidence_calibrated']),
                        'threat_intel_checked'  => $intelChecked,
                        'detection_method'      => 'DNS Verification Unavailable + Linear SVM (ONNX)',
                        'model_name'            => $mlResult['model_name'] ?? 'pirocheto/phishing-url-detection',
                        'explanation'           => 'Domain has no active DNS records (inaccessible or unregistered) and ML certainty is insufficient to classify as phishing.',
                        'features'              => $mlResult['features'] ?? null,
                        'risk_indicators'       => $combinedXai,
                        'xai_reasons'           => $combinedXai
                    ];
                }
                return $mlResult;
            }
        }

        // 4. DNS availability check when ML is offline (DNS failure alone does NOT prove phishing)
        if (!$dnsResult['has_dns'] && !empty($dnsResult['warnings'])) {
            $msg = implode('. ', $dnsResult['warnings']) . '. DNS failure does not confirm phishing; safety cannot be verified.';
            return [
                'flagged'               => false,
                'status'                => 'Unable to Verify',
                'prediction'            => 'unknown',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'DNS Verification Unavailable',
                'explanation'           => $msg,
                'risk_indicators'       => $dnsResult['warnings'],
                'xai_reasons'           => $dnsResult['warnings']
            ];
        }

        return null;
    }
}
