<?php
/**
 * URL Security Analyzer & Phishing Detection Engine
 * LinkSafe AI Backend
 * 
 * Routes URLs through the pre-trained Linear SVM ONNX prediction engine
 * and enforces strict validation (no automatic Safe classification for unknown URLs).
 */

require_once __DIR__ . '/ThreatIntelService.php';

class UrlAnalyzer {
    private const SUSPICIOUS_KEYWORDS = [
        'login', 'verify', 'update', 'account', 'secure', 'bank', 'free', 'win',
        'prize', 'claim', 'bonus', 'crypto', 'airdrop', 'wallet', 'signin',
        'authenticate', 'billing', 'support-service', 'password', 'webscr'
    ];

    private const RISKY_TLDS = [
        'xyz', 'top', 'club', 'tk', 'ml', 'ga', 'cf', 'gq', 'buzz', 'work', 'loan'
    ];

    private const COMPOUND_TLDS = [
        '.co.uk', '.com.au', '.co.jp', '.com.br', '.net.in', '.gov.in',
        '.org.uk', '.edu.in', '.co.in', '.net.vn', '.com.vn', '.org.in',
        '.ac.uk', '.gc.ca', '.gov.uk', '.fed.us', '.co.za', '.com.sg',
        '.com.mx', '.com.tr', '.ac.in'
    ];

    private const TINY_URL_SERVICES = [
        'bit.ly', 'tinyurl.com', 't.co', 'goo.gl', 'ow.ly', 'is.gd',
        'buff.ly', 'rebrand.ly', 'adf.ly', 'tiny.cc', 'shorturl.at',
        'cutt.ly', 'rb.gy', 'bit.do'
    ];

    /**
     * Main analysis method: Combines pre-trained Linear SVM ONNX model and multi-source intel
     */
    public static function analyze(string $rawUrl): array {
        $trimmed = trim($rawUrl);
        if (empty($trimmed)) {
            throw new InvalidArgumentException("URL cannot be empty");
        }

        // Normalize URL format
        if (!preg_match('#^https?://#i', $trimmed)) {
            $formattedUrl = 'https://' . $trimmed;
        } else {
            $formattedUrl = $trimmed;
        }

        // Validate URL structure
        $parsed = parse_url($formattedUrl);
        if ($parsed === false || empty($parsed['host']) || !str_contains($parsed['host'], '.')) {
            return [
                'url'              => $formattedUrl,
                'normalized_url'   => $formattedUrl,
                'domain'           => $trimmed,
                'status'           => 'Unable to Verify',
                'prediction'       => 'unknown',
                'risk_score'       => null,
                'confidence'       => 0.0,
                'detection_method' => 'Validation Error',
                'is_https'         => false,
                'explanation'      => 'Invalid URL structure or missing domain.'
            ];
        }

        $host = strtolower($parsed['host']);
        $path = $parsed['path'] ?? '';
        $isHttps = (strtolower($parsed['scheme'] ?? '') === 'https');

        // SSRF Guard: prevent scanning internal loopback private addresses in SSRF attack contexts
        if (self::isPrivateIp($host)) {
            return [
                'url'              => $formattedUrl,
                'normalized_url'   => $formattedUrl,
                'domain'           => $host,
                'status'           => 'Suspicious',
                'prediction'       => 'phishing',
                'risk_score'       => 0.95,
                'confidence'       => 0.99,
                'detection_method' => 'Security Heuristics (Private IP)',
                'is_https'         => $isHttps,
                'explanation'      => 'Target points to a private or internal loopback IP address, which is unsafe.'
            ];
        }

        // 1. Feature Extraction (for contextual reporting)
        $features = self::extractFeatures($formattedUrl, $host, $path, $isHttps);

        // 2. Primary Prediction Engine: Pre-trained Linear SVM ONNX Microservice
        try {
            $intelService = new ThreatIntelService();
            $intelResult = $intelService->scan($formattedUrl, $host, $isHttps, $features);
            if ($intelResult !== null) {
                $status = $intelResult['status'];
                $prediction = $intelResult['prediction'] ?? (
                    $status === 'Suspicious' ? 'phishing' : ($status === 'Safe' ? 'legitimate' : 'unknown')
                );
                $computedIndicators = !empty($intelResult['risk_indicators'])
                    ? $intelResult['risk_indicators']
                    : self::buildRiskIndicators($features);

                return [
                    'url'                   => $formattedUrl,
                    'normalized_url'        => $formattedUrl,
                    'domain'                => $host,
                    'status'                => $status,
                    'prediction'            => $prediction,
                    'risk_score'            => $intelResult['risk_score'] ?? null,
                    'confidence'            => isset($intelResult['confidence']) && $intelResult['confidence'] !== null ? (float)$intelResult['confidence'] : null,
                    'confidence_calibrated' => !empty($intelResult['confidence_calibrated']),
                    'detection_method'      => $intelResult['detection_method'] ?? 'Linear SVM (ONNX)',
                    'model_name'            => $intelResult['model_name'] ?? 'pirocheto/phishing-url-detection',
                    'is_https'              => $isHttps,
                    'explanation'           => $intelResult['explanation'],
                    'features'              => $intelResult['features'] ?? $features,
                    'risk_indicators'       => $computedIndicators
                ];
            }
        } catch (\Throwable $e) {
            // Log and handle fallback
        }

        // 3. Fallback Handling
        // Strictly comply with Requirement 7 & 8:
        // Do NOT automatically classify unknown URLs as Safe.
        // Do NOT use URL keywords or HTTPS alone to determine the final result.
        return self::applyFallbackRules($formattedUrl, $host, $isHttps, $features);
    }

    public static function extractFeatures(string $url, string $domain, string $path, bool $isHttps): array {
        $hasIp = (bool)preg_match('/\b\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}\b/', $domain);
        $dotCount = substr_count($url, '.');
        $slashCount = substr_count($url, '/');
        $hyphenCount = substr_count($url, '-');
        
        $cleanDomain = preg_replace('/^www\d*\./i', '', strtolower($domain));
        $domainParts = explode('.', $cleanDomain);
        $tld = end($domainParts);
        $hasRiskyTld = in_array(strtolower($tld), self::RISKY_TLDS, true);

        // Subdomain calculation with compound TLD awareness
        if ($hasIp) {
            $subdomainCount = 0;
        } else {
            $subDomainEval = $cleanDomain;
            $matchedCtld = false;
            foreach (self::COMPOUND_TLDS as $ctld) {
                if (str_ends_with($subDomainEval, $ctld)) {
                    $subDomainEval = substr($subDomainEval, 0, -strlen($ctld));
                    $subdomainCount = substr_count($subDomainEval, '.');
                    $matchedCtld = true;
                    break;
                }
            }
            if (!$matchedCtld) {
                $dotsInSub = substr_count($cleanDomain, '.');
                $subdomainCount = ($dotsInSub > 1) ? ($dotsInSub - 1) : 0;
            }
        }

        // Tiny URL detection
        $tinyUrl = 0;
        $dLow = strtolower($domain);
        foreach (self::TINY_URL_SERVICES as $shortener) {
            if ($dLow === $shortener || str_ends_with($dLow, '.' . $shortener)) {
                $tinyUrl = 1;
                break;
            }
        }

        $keywordCount = 0;
        $matchedKeywords = [];
        $lowerUrl = strtolower($url);
        foreach (self::SUSPICIOUS_KEYWORDS as $kw) {
            if (str_contains($lowerUrl, $kw)) {
                $keywordCount++;
                $matchedKeywords[] = $kw;
            }
        }

        // Special characters count
        $specialChars = '-=@_?&!%+$*~#';
        $specialCharCount = 0;
        for ($i = 0; $i < strlen($url); $i++) {
            if (str_contains($specialChars, $url[$i])) {
                $specialCharCount++;
            }
        }

        return [
            'url_length'           => strlen($url),
            'domain_length'        => strlen($cleanDomain),
            'path_length'          => strlen($path),
            'dot_count'            => $dotCount,
            'slash_count'          => $slashCount,
            'hyphen_count'         => $hyphenCount,
            'special_char_count'   => $specialCharCount,
            'has_https'            => $isHttps ? 1 : 0,
            'has_ip'               => $hasIp ? 1 : 0,
            'has_at_symbol'        => str_contains($url, '@') ? 1 : 0,
            'subdomain_count'      => $subdomainCount,
            'prefix_suffix_hyphen' => str_contains($cleanDomain, '-') ? 1 : 0,
            'tiny_url'             => $tinyUrl,
            'keyword_count'        => $keywordCount,
            'is_https'             => $isHttps,
            'has_risky_tld'        => $hasRiskyTld,
            'tld'                  => $tld,
            'matched_keywords'     => $matchedKeywords
        ];
    }

    /**
     * Fallback rules when primary ONNX microservice is unreachable.
     * Complies strictly with:
     * - Do not automatically classify unknown URLs as Safe.
     * - Do not use URL keywords or HTTPS alone to determine the final result.
     */
    private static function applyFallbackRules(string $url, string $domain, bool $isHttps, array $feats): array {
        // High-confidence malicious patterns (e.g. raw IP host) can still be flagged
        if (!empty($feats['has_ip'])) {
            return [
                'url'              => $url,
                'normalized_url'   => $url,
                'domain'           => $domain,
                'status'           => 'Suspicious',
                'prediction'       => 'phishing',
                'risk_score'       => 0.95,
                'confidence'       => 0.90,
                'detection_method' => 'Security Fallback (Raw IP)',
                'is_https'         => $isHttps,
                'explanation'      => 'Host uses a numerical IP address instead of a domain name.',
                'features'         => $feats
            ];
        }

        // For all other unknown URLs when the pre-trained ML model is offline:
        // Do NOT classify as Safe! Return Unable to Verify without fabricating confidence.
        return [
            'url'                   => $url,
            'normalized_url'        => $url,
            'domain'                => $domain,
            'status'                => 'Unable to Verify',
            'prediction'            => 'unknown',
            'risk_score'            => null,
            'confidence'            => null,
            'confidence_calibrated' => false,
            'detection_method'      => 'Classification Unavailable',
            'model_name'            => 'Linear SVM (ONNX) Offline',
            'is_https'              => $isHttps,
            'explanation'           => 'Pre-trained Linear SVM ONNX prediction engine is currently unreachable. Safety cannot be determined.',
            'features'              => $feats,
            'risk_indicators'       => self::buildRiskIndicators($feats)
        ];
    }

    /**
     * Builds factual, verified URL structural indicators from extracted features only.
     */
    public static function buildRiskIndicators(array $features): array {
        $indicators = [];
        if (!empty($features['has_ip'])) {
            $indicators[] = "Uses a raw IPv4 address instead of a registered domain name";
        }
        if (!empty($features['has_at_symbol'])) {
            $indicators[] = "Contains '@' symbol in URL path or authority section";
        }
        if (!empty($features['tiny_url'])) {
            $indicators[] = "Uses a known URL shortener domain that hides the final destination";
        }
        if (!empty($features['prefix_suffix_hyphen'])) {
            $indicators[] = "Domain contains hyphenated naming pattern";
        }
        if (isset($features['subdomain_count']) && (int)$features['subdomain_count'] >= 2) {
            $indicators[] = "Contains multiple subdomains ({$features['subdomain_count']} levels)";
        }
        if (isset($features['has_https']) && (int)$features['has_https'] === 0) {
            $indicators[] = "Unencrypted HTTP transport (no TLS/SSL)";
        }
        if (!empty($features['has_risky_tld'])) {
            $tld = $features['tld'] ?? '';
            $indicators[] = "Top-level domain (.{$tld}) is commonly abused in phishing campaigns";
        }
        if (!empty($features['url_length']) && (int)$features['url_length'] > 85) {
            $indicators[] = "Long URL string ({$features['url_length']} characters)";
        }
        return $indicators;
    }

    /**
     * Extracts unique HTTP/HTTPS URLs from freeform SMS or chat text.
     */
    public static function extractHttpUrls(string $text, int $limit = 10): array {
        if (trim($text) === '') {
            return [];
        }
        preg_match_all('/https?:\/\/[^\s<>"\'\)\]]+/i', $text, $matches);
        $urls = [];
        $seen = [];
        foreach ($matches[0] ?? [] as $raw) {
            $clean = rtrim($raw, ".,!?;:)>]\"'");
            if ($clean === '') {
                continue;
            }
            $parsed = parse_url($clean);
            if ($parsed === false || empty($parsed['host']) || !str_contains($parsed['host'], '.')) {
                continue;
            }
            $key = strtolower($clean);
            if (!isset($seen[$key])) {
                $seen[$key] = true;
                $urls[] = $clean;
                if (count($urls) >= $limit) {
                    break;
                }
            }
        }
        return $urls;
    }

    /**
     * Analyzes SMS/WhatsApp message wording separately from URL ML verdicts.
     * Never classifies a message as high-risk from a single keyword alone.
     */
    public static function analyzeMessageText(string $message, int $extractedUrlCount = 0): array {
        $lower = strtolower($message);
        $warnings = [];

        $categories = [
            [
                'category' => 'Urgency & Account Pressure',
                'severity' => 'Medium',
                'patterns' => ['urgent', 'immediately', 'within 24', 'suspended', 'deactivated', 'account locked', 'blocked', 'expire today', 'final notice', 'act now'],
                'detail'   => 'Uses artificial time pressure or threat of account suspension to rush user action.'
            ],
            [
                'category' => 'Credential / KYC / Financial Solicitation',
                'severity' => 'High',
                'patterns' => ['verify your account', 'confirm your identity', 'update kyc', 'kyc update', 'bank details', 'card details', 'cvv', 'pin code', 'enter otp', 'share otp', 'reset billing', 'payment failed'],
                'detail'   => 'Requests sensitive verification, KYC updates, banking info, or credential confirmation.'
            ],
            [
                'category' => 'Prize / Lottery / Free Reward Lure',
                'severity' => 'Medium',
                'patterns' => ['won a prize', 'congratulations', 'claim your reward', 'claim now', 'free gift', 'lottery', 'cash prize', 'airdrop', 'bonus reward'],
                'detail'   => 'Uses unsolicited prize, lottery, or free-reward bait commonly found in scam texts.'
            ],
            [
                'category' => 'Delivery / Tax / Authority Impersonation',
                'severity' => 'Medium',
                'patterns' => ['parcel held', 'package delayed', 'redelivery fee', 'customs fee', 'unpaid toll', 'tax refund', 'irs notice', 'courier attempt'],
                'detail'   => 'Mimics parcel delivery, toll, or government billing notifications.'
            ],
            [
                'category' => 'Action Lure With Link',
                'severity' => 'Low',
                'patterns' => ['click here', 'tap here', 'tap link', 'open link', 'visit link', 'click the link'],
                'detail'   => 'Combines explicit click/tap prompts with embedded links.'
            ]
        ];

        foreach ($categories as $cat) {
            $matched = [];
            foreach ($cat['patterns'] as $kw) {
                if (str_contains($lower, $kw)) {
                    $matched[] = $kw;
                }
            }
            if (!empty($matched)) {
                $warnings[] = [
                    'category'  => $cat['category'],
                    'severity'  => $cat['severity'],
                    'indicator' => 'Matched phrases: ' . implode(', ', array_slice($matched, 0, 3)),
                    'detail'    => $cat['detail']
                ];
            }
        }

        $signalCount = count($warnings);
        $hasHighSignal = false;
        foreach ($warnings as $w) {
            if ($w['severity'] === 'High') {
                $hasHighSignal = true;
                break;
            }
        }

        // Strict safeguard: a single keyword/category alone never elevates a message to High risk.
        if ($signalCount >= 2 && ($hasHighSignal || $signalCount >= 3)) {
            $riskLevel = 'High';
        } elseif ($signalCount >= 2 || ($signalCount === 1 && $extractedUrlCount > 0 && $hasHighSignal)) {
            $riskLevel = 'Medium';
        } else {
            $riskLevel = 'Low';
        }

        return [
            'message_risk_level' => $riskLevel,
            'signal_count'       => $signalCount,
            'message_warnings'   => $warnings
        ];
    }

    private static function isPrivateIp(string $host): bool {
        if (filter_var($host, FILTER_VALIDATE_IP)) {
            return !filter_var(
                $host,
                FILTER_VALIDATE_IP,
                FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE
            );
        }
        return ($host === 'localhost' || $host === '127.0.0.1' || $host === '::1');
    }
}
