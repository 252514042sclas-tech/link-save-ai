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

        // 0. Check protocol & offline .onion format BEFORE normalizing or calling network services
        $protoCheck = self::inspectProtocolAndDarkweb($trimmed);
        if (!empty($protoCheck['is_onion'])) {
            $normOnion = preg_match('#^[a-z]+://#i', $trimmed) ? $trimmed : ('http://' . $trimmed);
            $parsedOnion = parse_url($normOnion);
            $onionHost = strtolower($parsedOnion['host'] ?? $trimmed);
            $onionPath = $parsedOnion['path'] ?? '';
            $isHttpsOnion = (strtolower($parsedOnion['scheme'] ?? '') === 'https');
            $features = self::extractFeatures($normOnion, $onionHost, $onionPath, $isHttpsOnion);
            $onionVersion = $protoCheck['onion_version'] ?? '.onion hidden-service format';
            $xai = array_values(array_unique(array_merge([
                "Recognized .onion dark-web address ($onionVersion)",
                "Offline format analysis only — dark-web networks were NOT accessed or crawled",
                "Unable to Fully Verify: external DNS/TLS reputation checks are unavailable for .onion services"
            ], self::buildRiskIndicators($features))));

            return [
                'url'                   => $normOnion,
                'normalized_url'        => $normOnion,
                'domain'                => $onionHost,
                'status'                => 'Unable to Verify',
                'prediction'            => 'unknown',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'Offline .onion Format Analyzer',
                'model_name'            => 'Offline Format Inspection (No Network Access)',
                'is_https'              => $isHttpsOnion,
                'explanation'           => "Unable to Fully Verify: Detected a .onion address ($onionVersion). Offline structural analysis only; dark-web networks were never accessed.",
                'features'              => $features,
                'risk_indicators'       => $xai,
                'xai_reasons'           => $xai
            ];
        }

        if (!empty($protoCheck['is_unsupported_protocol'])) {
            $scheme = $protoCheck['scheme'] ?: 'unknown';
            $reason = "Unsupported protocol '{$scheme}://': only HTTP and HTTPS URLs are supported for web verification.";
            return [
                'url'                   => $trimmed,
                'normalized_url'        => $trimmed,
                'domain'                => $trimmed,
                'status'                => 'Unable to Verify',
                'prediction'            => 'unknown',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'Protocol Validation (Offline)',
                'model_name'            => 'Offline Protocol Guard',
                'is_https'              => false,
                'explanation'           => "Unable to Fully Verify: $reason",
                'features'              => [],
                'risk_indicators'       => [$reason],
                'xai_reasons'           => [$reason]
            ];
        }

        // Normalize HTTP/HTTPS URL format
        if (!preg_match('#^https?://#i', $trimmed)) {
            $formattedUrl = 'https://' . $trimmed;
        } else {
            $formattedUrl = $trimmed;
        }

        // Validate URL syntax (allow numeric obfuscated IPs to reach SSRF guard)
        $parsed = parse_url($formattedUrl);
        $rawHost = strtolower($parsed['host'] ?? '');
        $cleanHostNoBracket = trim($rawHost, '[]');
        $isNumericIpHost = (bool)preg_match('/^(?:0x[0-9a-f]+|\d{7,10})$/i', $cleanHostNoBracket);
        if ($parsed === false || empty($rawHost) || (!str_contains($rawHost, '.') && !str_contains($rawHost, ':') && !$isNumericIpHost)) {
            return [
                'url'                   => $formattedUrl,
                'normalized_url'        => $formattedUrl,
                'domain'                => $trimmed,
                'status'                => 'Unable to Verify',
                'prediction'            => 'unknown',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'Validation Error',
                'model_name'            => 'URL Syntax Validator',
                'is_https'              => false,
                'explanation'           => 'Invalid URL structure or missing domain. Safety cannot be verified.',
                'features'              => [],
                'risk_indicators'       => ['Invalid or malformed URL syntax'],
                'xai_reasons'           => ['Invalid or malformed URL syntax']
            ];
        }

        $host = $rawHost;
        $path = $parsed['path'] ?? '';
        $isHttps = (strtolower($parsed['scheme'] ?? '') === 'https');

        // 1. SSRF Guard: block private, loopback, link-local, reserved, and numeric/hex obfuscated internal IPs
        if (self::isPrivateIp($cleanHostNoBracket)) {
            $ssrfReason = 'Target points to a private, loopback, or internal IP/hostname, blocked for SSRF protection.';
            return [
                'url'                   => $formattedUrl,
                'normalized_url'        => $formattedUrl,
                'domain'                => $host,
                'status'                => 'Suspicious',
                'prediction'            => 'phishing',
                'risk_score'            => null,
                'confidence'            => null,
                'confidence_calibrated' => false,
                'detection_method'      => 'SSRF & Private Network Guard',
                'model_name'            => 'SSRF Guard',
                'is_https'              => $isHttps,
                'explanation'           => $ssrfReason,
                'features'              => self::extractFeatures($formattedUrl, $host, $path, $isHttps),
                'risk_indicators'       => [$ssrfReason],
                'xai_reasons'           => [$ssrfReason]
            ];
        }

        // 2. Feature Extraction
        $features = self::extractFeatures($formattedUrl, $host, $path, $isHttps);

        // 3. Multi-Source Orchestrator (SSRF DNS, Threat Intel, Linear SVM ONNX)
        try {
            $intelService = new ThreatIntelService();
            $intelResult = $intelService->scan($formattedUrl, $cleanHostNoBracket, $isHttps, $features);
            if ($intelResult !== null) {
                $status = $intelResult['status'];
                $prediction = $intelResult['prediction'] ?? (
                    $status === 'Malicious' ? 'malicious' : (
                        $status === 'Suspicious' ? 'phishing' : ($status === 'Safe' ? 'legitimate' : 'unknown')
                    )
                );
                $intelChecked = !empty($intelResult['threat_intel_checked']);
                $isDemoDomain = self::isDemonstrationDomain($host);

                $mlPredictionLabel = match ($prediction) {
                    'legitimate' => 'Low Risk (Legitimate)',
                    'phishing'   => 'Suspicious (Phishing)',
                    'malicious'  => 'Malicious',
                    default      => 'Inconclusive'
                };

                $mergedFeatures = array_merge(
                    $features,
                    is_array($intelResult['features'] ?? null) ? $intelResult['features'] : []
                );

                $computedIndicators = !empty($intelResult['risk_indicators'])
                    ? $intelResult['risk_indicators']
                    : self::buildRiskIndicators($mergedFeatures);
                $xaiReasons = !empty($intelResult['xai_reasons'])
                    ? $intelResult['xai_reasons']
                    : $computedIndicators;

                if (!empty($mergedFeatures['has_redirect_param'])) {
                    $redirReason = "Contains embedded redirect parameter pointing to another URL (" . ($mergedFeatures['redirect_target'] ?? 'external target') . ")";
                    $computedIndicators[] = $redirReason;
                    $xaiReasons[] = $redirReason;
                    $computedIndicators = array_values(array_unique($computedIndicators));
                    $xaiReasons = array_values(array_unique($xaiReasons));
                }

                $explanation = $intelResult['explanation'];
                $riskScore = $intelResult['risk_score'] ?? null;

                if ($isDemoDomain) {
                    $verificationStatus = 'Demonstration Domain / Not Verified';
                    if ($status === 'Safe') {
                        $status = 'Unable to Verify';
                        $riskScore = null;
                        $explanation = "Reserved demonstration domain ($host) — cannot be verified as an operational destination. Linear SVM (ONNX) returned {$mlPredictionLabel}, which is not verification of safety.";
                    }
                    array_unshift(
                        $xaiReasons,
                        "Reserved RFC 2606 / demonstration domain ($host) — marked as Demonstration Domain / Not Verified."
                    );
                } elseif ($status === 'Malicious' || (!empty($intelResult['flagged']) && $intelChecked)) {
                    $verificationStatus = 'Threat Confirmed by Threat Intel';
                } elseif ($status === 'Suspicious') {
                    $verificationStatus = 'Flagged Suspicious';
                } elseif ($status === 'Unable to Verify') {
                    $verificationStatus = 'Unable to Verify';
                } elseif ($intelChecked) {
                    $verificationStatus = 'Verified Clean (Threat Intel + ML)';
                    $xaiReasons = array_values(array_unique(array_merge(
                        $xaiReasons,
                        self::buildSafeVerificationChecks($mergedFeatures)
                    )));
                } else {
                    $verificationStatus = 'Unable to Verify';
                    $xaiReasons = array_values(array_unique(array_merge(
                        $xaiReasons,
                        self::buildSafeVerificationChecks($mergedFeatures),
                        ['External threat intelligence (Google Safe Browsing / VirusTotal) is unavailable or unconfigured to independently verify this URL.']
                    )));
                }

                return [
                    'url'                     => $formattedUrl,
                    'normalized_url'          => $formattedUrl,
                    'domain'                  => $host,
                    'status'                  => $status,
                    'prediction'              => $prediction,
                    'ml_prediction_label'     => $mlPredictionLabel,
                    'verification_status'     => $verificationStatus,
                    'is_demonstration_domain' => $isDemoDomain,
                    'threat_intel_checked'    => $intelChecked,
                    'risk_score'              => $riskScore,
                    'confidence'              => isset($intelResult['confidence']) && $intelResult['confidence'] !== null ? (float)$intelResult['confidence'] : null,
                    'confidence_calibrated'   => !empty($intelResult['confidence_calibrated']),
                    'detection_method'        => $intelResult['detection_method'] ?? 'Linear SVM (ONNX)',
                    'model_name'              => $intelResult['model_name'] ?? 'pirocheto/phishing-url-detection',
                    'is_https'                => $isHttps,
                    'explanation'             => $explanation,
                    'features'                => $mergedFeatures,
                    'risk_indicators'         => $computedIndicators,
                    'xai_reasons'             => array_values(array_unique($xaiReasons))
                ];
            }
        } catch (\Throwable $e) {
            // Defer cleanly to offline Unable to Verify fallback
        }

        // 4. Fallback Handling (never auto-classify unknown URLs as Safe)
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

        // Passive redirect query-parameter analysis (no outbound SSRF requests)
        $hasRedirectParam = 0;
        $redirectTarget = null;
        $queryString = parse_url($url, PHP_URL_QUERY);
        if (is_string($queryString) && $queryString !== '') {
            parse_str($queryString, $queryParams);
            $redirectKeys = ['url', 'redirect', 'redirect_uri', 'redirect_url', 'next', 'target', 'dest', 'destination', 'goto', 'return', 'return_to', 'to', 'u', 'r'];
            foreach ($redirectKeys as $rk) {
                if (!empty($queryParams[$rk]) && is_string($queryParams[$rk])) {
                    $candidateVal = trim($queryParams[$rk]);
                    if (preg_match('#^https?://#i', $candidateVal)) {
                        $hasRedirectParam = 1;
                        $redirectTarget = substr($candidateVal, 0, 200);
                        break;
                    }
                }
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
            'has_redirect_param'   => $hasRedirectParam,
            'redirect_target'      => $redirectTarget,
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
        // When primary ONNX model is unavailable, never hardcode phishing or fabricate confidence scores.
        // Report structural observations honestly under Unable to Verify.
        $indicators = self::buildRiskIndicators($feats);
        $explanation = !empty($feats['has_ip'])
            ? 'Host uses a numerical IP address instead of a domain name, and the Linear SVM ONNX engine is currently unreachable. Safety cannot be verified.'
            : 'Pre-trained Linear SVM ONNX prediction engine is currently unreachable. Safety cannot be determined.';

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
            'explanation'           => $explanation,
            'features'              => $feats,
            'risk_indicators'       => $indicators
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
        if (!empty($features['has_redirect_param'])) {
            $indicators[] = "Contains embedded redirect parameter pointing to another URL (" . ($features['redirect_target'] ?? 'external target') . ")";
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
            $indicators[] = "Unusual URL length ({$features['url_length']} characters)";
        }
        if (!empty($features['matched_keywords']) && is_array($features['matched_keywords'])) {
            $kwList = implode(', ', array_slice($features['matched_keywords'], 0, 5));
            $indicators[] = "Misleading or sensitive verification wording detected: {$kwList}";
        }
        return $indicators;
    }

    /**
     * Builds factual passed-check statements ONLY from extracted features when classified as Safe.
     * Clarifies that no suspicious indicators were detected and a prediction is not proof of safety.
     */
    public static function buildSafeVerificationChecks(array $features): array {
        $checks = [];
        if (isset($features['has_https']) && (int)$features['has_https'] === 1) {
            $checks[] = "Encrypted HTTPS transport check passed";
        }
        if (isset($features['has_ip']) && (int)$features['has_ip'] === 0) {
            $checks[] = "Standard domain structure check passed (no raw IP address used)";
        }
        if (isset($features['url_length']) && (int)$features['url_length'] <= 85) {
            $len = (int)$features['url_length'];
            $checks[] = "URL length within normal range ({$len} characters)";
        }
        if (isset($features['subdomain_count']) && (int)$features['subdomain_count'] <= 1) {
            $sub = (int)$features['subdomain_count'];
            $checks[] = "Normal domain hierarchy ({$sub} subdomain level(s))";
        }
        if (isset($features['keyword_count']) && (int)$features['keyword_count'] === 0) {
            $checks[] = "No misleading login, urgency, or verification wording detected";
        }
        if (empty($features['has_at_symbol']) && empty($features['tiny_url'])) {
            $checks[] = "No credential '@' redirection or destination-hiding shortener detected";
        }
        if (empty($features['has_risky_tld']) && !empty($features['tld'])) {
            $tld = htmlspecialchars((string)$features['tld'], ENT_QUOTES, 'UTF-8');
            $checks[] = "Domain extension (.{$tld}) passed risky-TLD screening";
        }
        $checks[] = "No suspicious indicators were detected by the Linear SVM (ONNX) model. Note: a model prediction indicates low observed risk and is not absolute proof of safety.";
        return $checks;
    }

    public static function isDemonstrationDomain(string $host): bool {
        $clean = preg_replace('/^www\d*\./i', '', strtolower(trim($host, "[] \t\n\r\0\x0B")));
        if ($clean === '') {
            return false;
        }
        if (in_array($clean, ['example.com', 'example.org', 'example.net', 'example.edu'], true)) {
            return true;
        }
        foreach (['.example.com', '.example.org', '.example.net', '.example', '.test', '.invalid'] as $suffix) {
            if (str_ends_with($clean, $suffix)) {
                return true;
            }
        }
        return false;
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
     * Extracts unique HTTP/HTTPS, .onion, and unsupported-scheme URLs (e.g. ftp://, javascript:)
     * from SMS/WhatsApp message text without matching ordinary punctuation/sentences.
     */
    public static function extractMessageCandidateUrls(string $text, int $limit = 10): array {
        if (trim($text) === '') {
            return [];
        }
        preg_match_all(
            '/(?:https?|ftp|ftps|tor|file):\/\/[^\s<>"\'\)\]]+|javascript:[^\s<>"\'\)\]]+|(?:[a-z0-9-]+\.)+onion(?::\d{1,5})?(?:\/[^\s<>"\'\)\]]*)?/i',
            $text,
            $matches
        );
        $urls = [];
        $seen = [];
        foreach ($matches[0] ?? [] as $raw) {
            $clean = rtrim($raw, ".,!?;:)>]\"'");
            if ($clean === '') {
                continue;
            }
            $parsed = parse_url($clean);
            $path = $parsed['path'] ?? '';
            $normKey = ($path === '/' && empty($parsed['query']) && empty($parsed['fragment']))
                ? strtolower(rtrim($clean, '/'))
                : strtolower($clean);
            if (!isset($seen[$normKey])) {
                $seen[$normKey] = true;
                $urls[] = $clean;
                if (count($urls) >= $limit) {
                    break;
                }
            }
        }
        return $urls;
    }

    /**
     * Layer 1: Analyzes SMS/WhatsApp message wording independently from URL ML verdicts.
     * Strips URLs before lexical wording checks so URL strings do not contaminate prose analysis.
     */
    public static function analyzeMessageText(string $message, int $extractedUrlCount = 0): array {
        $warnings = [];
        $totalIndicatorMatches = 0;
        // Isolate natural message prose by removing URLs before prose-wording inspection
        $proseOnly = preg_replace('/(?:https?|ftp|ftps|tor|file):\/\/\S+/i', ' ', $message) ?? $message;

        $categories = [
            [
                'category' => 'Urgent Alert & Time Pressure',
                'severity' => 'Medium',
                'patterns' => [
                    'urgent alert', 'urgent notice', 'urgent', 'security alert',
                    'immediate action', 'immediately', 'respond immediately',
                    'act now', 'act fast', 'right away', 'asap', 'within 24', 'within 12',
                    'expire today', 'expires today', 'expiring soon', 'today only',
                    'final notice', 'final warning', 'last warning',
                    'limited time', 'time-sensitive', 'unusual activity',
                    'unauthorized login', 'unauthorized access', 'unusual sign-in'
                ],
                'detail'   => 'Uses urgent alert framing or artificial time pressure to rush user action.'
            ],
            [
                'category' => 'Account Suspension Threat',
                'severity' => 'Medium',
                'patterns' => [
                    'account suspension', 'account will be suspended', 'account has been suspended',
                    'will be suspended', 'has been suspended', 'suspended',
                    'deactivated', 'account locked', 'locked out',
                    'account blocked', 'temporarily blocked', 'account disabled',
                    'restricted access', 'account termination', 'will be closed',
                    'on hold', 'compromised'
                ],
                'detail'   => 'Threatens account suspension, lockout, or restriction if action is not taken.'
            ],
            [
                'category' => 'Immediate Verification Request',
                'severity' => 'Medium',
                'patterns' => [
                    'immediate verification', 'verify immediately', 'confirm immediately',
                    'verify now', 'confirm now', 'verify your account',
                    'confirm your account', 'confirm your identity', 'verify your identity',
                    'validate your account', 're-verify', 'reactivate your account',
                    'unlock your account', 'restore access', 'verify within',
                    'log in to verify', 'sign in to verify', 'verify details'
                ],
                'detail'   => 'Pressures the recipient to verify, confirm, or reactivate an account right away.'
            ],
            [
                'category' => 'Sensitive Information Solicitation',
                'severity' => 'High',
                'patterns' => [
                    'sensitive information', 'personal information', 'personal details',
                    'bank details', 'banking details', 'bank account',
                    'credit card', 'debit card', 'card details', 'card number',
                    'cvv', 'pin code', 'atm pin', 'enter pin', 'share pin',
                    'enter otp', 'share otp', 'provide otp', 'one-time password', 'otp',
                    'verification code', 'passcode', 'login credentials',
                    'confirm your password', 'enter password', 'password',
                    'social security', 'ssn', 'update kyc', 'kyc update',
                    'pan card', 'aadhaar', 'routing number', 'account number'
                ],
                'detail'   => 'Requests sensitive personal, banking, card, password, PIN, or OTP credentials.'
            ],
            [
                'category' => 'Suspicious Payment Request',
                'severity' => 'High',
                'patterns' => [
                    'send payment', 'payment request', 'pay fee', 'processing fee',
                    'redelivery fee', 'customs fee', 'unlock fee', 'wire transfer',
                    'transfer money', 'pay now', 'pay immediately', 'payment required',
                    'billing details', 'payment details', 'reset billing', 'payment failed',
                    'invoice overdue', 'unpaid toll', 'upi payment'
                ],
                'detail'   => 'Requests unexpected payment, processing fee, transfer, or billing details.'
            ],
            [
                'category' => 'Prize & Reward Scam Claim',
                'severity' => 'Medium',
                'patterns' => [
                    'won a free prize', 'won a prize', 'free prize', 'claim your reward',
                    'claim your prize', 'claim reward', 'claim prize', 'claim now',
                    'congratulations', 'cash prize', 'cash reward', 'selected to win',
                    'you are a winner', 'lucky winner', 'free gift', 'lottery',
                    'airdrop', 'bonus reward'
                ],
                'detail'   => 'Uses unsolicited prize, lottery, or reward claim lures common in scam messages.'
            ],
            [
                'category' => 'Delivery / Authority Impersonation',
                'severity' => 'Medium',
                'patterns' => [
                    'parcel held', 'package delayed', 'tax refund',
                    'irs notice', 'courier attempt', 'refund pending'
                ],
                'detail'   => 'Impersonates courier delivery notices or government/tax authorities.'
            ],
            [
                'category' => 'Action Lure With Link',
                'severity' => 'Low',
                'patterns' => [
                    'click here', 'tap here', 'tap link', 'open link',
                    'visit link', 'click the link', 'follow this link', 'use the link'
                ],
                'detail'   => 'Combines explicit click/tap instructions with embedded links.'
            ]
        ];

        foreach ($categories as $cat) {
            $matched = [];
            foreach ($cat['patterns'] as $kw) {
                $regex = '/\b' . str_replace('\ ', '\s+', preg_quote($kw, '/')) . '\b/i';
                if (preg_match($regex, $proseOnly)) {
                    $subsumed = false;
                    foreach ($matched as $prev) {
                        if (str_contains($prev, $kw)) {
                            $subsumed = true;
                            break;
                        }
                    }
                    if (!$subsumed) {
                        $matched[] = $kw;
                    }
                }
            }
            if (!empty($matched)) {
                $totalIndicatorMatches += count($matched);
                $warnings[] = [
                    'category'  => $cat['category'],
                    'severity'  => $cat['severity'],
                    'indicator' => 'Matched phrases: ' . implode(', ', array_slice($matched, 0, 5)),
                    'detail'    => $cat['detail']
                ];
            }
        }

        $categoryNames = array_map(fn($w) => $w['category'], $warnings);
        $hasHighSeverity = false;
        $seriousCategoryCount = 0;
        foreach ($warnings as $w) {
            if ($w['severity'] === 'High') {
                $hasHighSeverity = true;
            }
            if ($w['severity'] !== 'Low') {
                $seriousCategoryCount++;
            }
        }

        // Combined Layer 1 Risk Calibration:
        // - High: High-severity credential/payment solicitation, OR >= 2 serious categories
        //   (e.g., Prize + Urgency, Account Suspension + Verification), OR >= 3 total indicators with serious signal.
        // - Medium: 1 serious category or >= 2 Low indicators.
        // - Low: 0 suspicious indicators.
        if (
            $hasHighSeverity ||
            $seriousCategoryCount >= 2 ||
            ($seriousCategoryCount >= 1 && $totalIndicatorMatches >= 3) ||
            (in_array('Prize & Reward Scam Claim', $categoryNames, true) && in_array('Urgent Alert & Time Pressure', $categoryNames, true)) ||
            (in_array('Account Suspension Threat', $categoryNames, true) && in_array('Urgent Alert & Time Pressure', $categoryNames, true))
        ) {
            $riskLevel = 'High';
        } elseif ($seriousCategoryCount >= 1 || $totalIndicatorMatches >= 1) {
            $riskLevel = 'Medium';
        } else {
            $riskLevel = 'Low';
        }

        return [
            'message_risk_level' => $riskLevel,
            'signal_count'       => $totalIndicatorMatches,
            'category_count'     => count($warnings),
            'message_warnings'   => $warnings
        ];
    }

    private static function inspectProtocolAndDarkweb(string $rawUrl): array {
        $trimmed = trim($rawUrl);
        if (preg_match('/^([a-zA-Z][a-zA-Z0-9+.-]*):/', $trimmed, $m)) {
            $scheme = strtolower($m[1]);
            $hasAuthorityOrNonWeb = in_array($scheme, ['http', 'https', 'ftp', 'ftps', 'tor', 'file', 'javascript', 'data', 'about', 'chrome'], true)
                || str_contains(explode('/', $trimmed)[0], '://');
            if ($hasAuthorityOrNonWeb && !in_array($scheme, ['http', 'https'], true)) {
                $parsed = parse_url(str_contains($trimmed, '://') ? $trimmed : ('unsupported://' . $trimmed));
                $host = strtolower($parsed['host'] ?? '');
                $isOnion = str_ends_with($host, '.onion');
                return [
                    'is_onion'                => $isOnion,
                    'onion_version'           => $isOnion ? self::classifyOnionLabel($host) : null,
                    'is_unsupported_protocol' => true,
                    'scheme'                  => $scheme
                ];
            }
        }

        $normalized = preg_match('#^https?://#i', $trimmed) ? $trimmed : ('https://' . $trimmed);
        $parsed = parse_url($normalized);
        $host = strtolower($parsed['host'] ?? '');
        if (!empty($host) && str_ends_with($host, '.onion')) {
            return [
                'is_onion'                => true,
                'onion_version'           => self::classifyOnionLabel($host),
                'is_unsupported_protocol' => false,
                'scheme'                  => strtolower($parsed['scheme'] ?? 'http')
            ];
        }

        return [
            'is_onion'                => false,
            'onion_version'           => null,
            'is_unsupported_protocol' => false,
            'scheme'                  => strtolower($parsed['scheme'] ?? 'https')
        ];
    }

    private static function classifyOnionLabel(string $host): string {
        $base = substr($host, 0, -strlen('.onion'));
        $parts = explode('.', $base);
        $label = end($parts);
        if (preg_match('/^[a-z2-7]{56}$/', $label)) {
            return 'v3 (56-char Onion service format)';
        }
        if (preg_match('/^[a-z2-7]{16}$/', $label)) {
            return 'v2 (16-char legacy Onion format)';
        }
        return 'unrecognized/malformed .onion label';
    }

    public static function isPrivateIp(string $host): bool {
        $clean = strtolower(trim($host, "[] \t\n\r\0\x0B"));
        if (in_array($clean, ['localhost', 'ip6-localhost', 'localhost.localdomain'], true) || str_ends_with($clean, '.local') || str_ends_with($clean, '.internal')) {
            return true;
        }
        if (filter_var($clean, FILTER_VALIDATE_IP)) {
            return !filter_var(
                $clean,
                FILTER_VALIDATE_IP,
                FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE
            );
        }
        // Decimal or hex obfuscated single-integer IPv4 hosts (e.g. 2130706433 or 0x7f000001)
        if (preg_match('/^(?:0x[0-9a-f]+|\d{7,10})$/i', $clean)) {
            $intVal = str_starts_with($clean, '0x') ? hexdec(substr($clean, 2)) : (int)$clean;
            if ($intVal >= 0 && $intVal <= 0xFFFFFFFF) {
                $dotted = long2ip((int)$intVal);
                return !filter_var($dotted, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE);
            }
        }
        return false;
    }
}
