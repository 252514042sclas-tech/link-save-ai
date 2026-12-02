<?php
/**
 * DNS & Domain Reputation Inspector
 * LinkSafe AI Backend
 */

class WhoisDnsService {
    private float $timeout;
    private bool $enabled;

    public function __construct(array $config) {
        $this->timeout = (float)($config['timeout'] ?? 1.5);
        $this->enabled = (bool)($config['enabled'] ?? true);
    }

    public function inspectDomain(string $domain): array {
        if (!$this->enabled) {
            return ['has_dns' => true, 'has_mx' => true, 'warnings' => []];
        }

        $warnings = [];
        $domain = strtolower(trim($domain));

        // Check DNS A/AAAA records
        $hasA = checkdnsrr($domain, 'A');
        $hasAaaa = checkdnsrr($domain, 'AAAA');
        $hasDns = ($hasA || $hasAaaa);

        if (!$hasDns) {
            $warnings[] = "Domain does not have active DNS A/AAAA records (unreachable or sinkholed)";
        }

        // Check MX records (most deceptive phishing sites don't configure mail servers)
        $hasMx = checkdnsrr($domain, 'MX');

        // Check raw IP host
        $isRawIp = (bool)preg_match('/\b\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}\b/', $domain);
        if ($isRawIp) {
            $warnings[] = "Target uses direct IP routing without domain registration";
        }

        return [
            'domain'   => $domain,
            'has_dns'  => $hasDns,
            'has_mx'   => $hasMx,
            'warnings' => $warnings
        ];
    }
}

