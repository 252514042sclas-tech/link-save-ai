<?php
/**
 * DNS & Domain Reputation Inspector (with SSRF resolved-IP checks)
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
        $domain = strtolower(trim($domain));
        if (!$this->enabled || empty($domain) || str_ends_with($domain, '.onion')) {
            return [
                'domain'              => $domain,
                'has_dns'             => true,
                'has_mx'              => false,
                'resolves_private_ip' => false,
                'resolved_ips'        => [],
                'warnings'            => []
            ];
        }

        $warnings = [];
        $resolvedIps = [];
        $resolvesPrivate = false;

        // Check raw IP host
        $isRawIp = (bool)filter_var(trim($domain, '[]'), FILTER_VALIDATE_IP);
        if ($isRawIp) {
            $cleanIp = trim($domain, '[]');
            $resolvedIps[] = $cleanIp;
            if (!filter_var($cleanIp, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE)) {
                $resolvesPrivate = true;
                $warnings[] = "Target points to a private, loopback, or reserved IP range (SSRF risk)";
            } else {
                $warnings[] = "Target uses direct IP routing instead of a registered domain name";
            }
            return [
                'domain'              => $domain,
                'has_dns'             => true,
                'has_mx'              => false,
                'resolves_private_ip' => $resolvesPrivate,
                'resolved_ips'        => $resolvedIps,
                'warnings'            => $warnings
            ];
        }

        // Resolve A and AAAA records passively without connecting to the host
        $hasA = @checkdnsrr($domain, 'A');
        $hasAaaa = @checkdnsrr($domain, 'AAAA');
        $hasDns = ($hasA || $hasAaaa);

        if ($hasA) {
            $aRecords = @dns_get_record($domain, DNS_A);
            if (is_array($aRecords)) {
                foreach ($aRecords as $rec) {
                    if (!empty($rec['ip'])) {
                        $resolvedIps[] = $rec['ip'];
                    }
                }
            }
        }
        if ($hasAaaa) {
            $aaaaRecords = @dns_get_record($domain, DNS_AAAA);
            if (is_array($aaaaRecords)) {
                foreach ($aaaaRecords as $rec) {
                    if (!empty($rec['ipv6'])) {
                        $resolvedIps[] = $rec['ipv6'];
                    }
                }
            }
        }

        foreach ($resolvedIps as $ip) {
            if (!filter_var($ip, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE)) {
                $resolvesPrivate = true;
                $warnings[] = "Domain resolves to a private or internal IP address ($ip), blocked for SSRF protection";
                break;
            }
        }

        if (!$hasDns) {
            $warnings[] = "Domain does not have active DNS A/AAAA records (inaccessible or unregistered)";
        }

        $hasMx = @checkdnsrr($domain, 'MX');

        return [
            'domain'              => $domain,
            'has_dns'             => $hasDns,
            'has_mx'              => $hasMx,
            'resolves_private_ip' => $resolvesPrivate,
            'resolved_ips'        => $resolvedIps,
            'warnings'            => $warnings
        ];
    }
}
