"""
LinkSafe AI - URL Feature Extraction Module
Extracts lexical, structural, and heuristic features from URL strings
for Decision Tree phishing classification.
"""

import re
from urllib.parse import urlparse
from typing import Dict, Any, List

FEATURE_NAMES = [
    'url_length',
    'domain_length',
    'path_length',
    'dot_count',
    'slash_count',
    'hyphen_count',
    'special_char_count',
    'has_https',
    'has_ip',
    'has_at_symbol',
    'subdomain_count',
    'prefix_suffix_hyphen',
    'tiny_url',
    'keyword_count'
]

# Known URL shortener services commonly leveraged in phishing/obfuscation
TINY_URL_SERVICES = {
    'bit.ly', 'tinyurl.com', 't.co', 'goo.gl', 'ow.ly', 'is.gd',
    'buff.ly', 'rebrand.ly', 'adf.ly', 'tiny.cc', 'shorturl.at',
    'cutt.ly', 'rb.gy', 'bit.do'
}

# High-frequency phishing trigger keywords identified in threat intelligence
SUSPICIOUS_KEYWORDS = [
    'login', 'verify', 'update', 'account', 'secure', 'bank',
    'free', 'win', 'prize', 'claim', 'bonus', 'crypto', 'airdrop',
    'wallet', 'signin', 'authenticate', 'billing', 'password',
    'webscr', 'alert', 'confirm', 'support', 'recover', 'token'
]

# IPv4 regex pattern
IPV4_PATTERN = re.compile(r'\b(?:\d{1,3}\.){3}\d{1,3}\b')

# Characters considered special in URL structure
SPECIAL_CHARACTERS = set('-=@_?&!%+$*~#')

# Common compound public suffixes to prevent false subdomain detection
COMPOUND_TLDS = (
    '.co.uk', '.com.au', '.co.jp', '.com.br', '.net.in', '.gov.in',
    '.org.uk', '.edu.in', '.co.in', '.net.vn', '.com.vn', '.org.in',
    '.ac.uk', '.gc.ca', '.gov.uk', '.fed.us', '.co.za', '.com.sg',
    '.com.mx', '.com.tr', '.ac.in'
)


def extract_url_features(url: str) -> Dict[str, Any]:
    """
    Extracts all decision tree input features from a raw URL.
    Returns a dictionary of feature names mapped to numerical values.
    """
    if not isinstance(url, str):
        url = str(url) if url is not None else ""

    url_clean = url.strip()
    url_lower = url_clean.lower()

    # Prepend scheme if missing for accurate urlparse parsing
    if not (url_lower.startswith('http://') or url_lower.startswith('https://')):
        parsed = urlparse('https://' + url_lower)
        has_https = 0
    else:
        parsed = urlparse(url_lower)
        has_https = 1 if parsed.scheme == 'https' else 0

    raw_domain = parsed.netloc or ''
    # Strip port if present
    if ':' in raw_domain and not raw_domain.endswith(']'):
        raw_domain = raw_domain.split(':')[0]
    path = parsed.path or ''

    # Clean domain: normalize standard 'www.' prefix for fair metric evaluation
    clean_domain = re.sub(r'^www\d*\.', '', raw_domain.lower())

    # Feature 1: Total URL length
    url_length = len(url_clean)

    # Feature 2: Domain length (using normalized clean domain)
    domain_length = len(clean_domain) if clean_domain else len(raw_domain)

    # Feature 3: Path length
    path_length = len(path)

    # Feature 4: Dot count in total URL
    dot_count = url_clean.count('.')

    # Feature 5: Slash count in total URL
    slash_count = url_clean.count('/')

    # Feature 6: Hyphen count in total URL
    hyphen_count = url_clean.count('-')

    # Feature 7: Special character count
    special_char_count = sum(1 for c in url_clean if c in SPECIAL_CHARACTERS)

    # Feature 8: Has HTTPS (computed above)

    # Feature 9: Has IP address in domain
    has_ip = 1 if IPV4_PATTERN.search(raw_domain) else 0

    # Feature 10: Has '@' symbol in URL
    has_at_symbol = 1 if '@' in url_clean else 0

    # Feature 11: Subdomain count (IP addresses have 0 subdomains)
    if has_ip == 1:
        subdomain_count = 0
    else:
        matched_ctld = False
        sub_eval = clean_domain
        for ctld in COMPOUND_TLDS:
            if sub_eval.endswith(ctld):
                sub_eval = sub_eval[:-len(ctld)]
                subdomain_count = sub_eval.count('.')
                matched_ctld = True
                break
        if not matched_ctld:
            dots_in_domain = clean_domain.count('.')
            subdomain_count = max(0, dots_in_domain - 1) if dots_in_domain > 1 else 0

    # Feature 12: Prefix / Suffix hyphen in registered domain
    prefix_suffix_hyphen = 1 if '-' in clean_domain else 0

    # Feature 13: TinyURL shortener service (exact domain or subdomain match only)
    tiny_url = 0
    d_low = raw_domain.lower()
    for shortener in TINY_URL_SERVICES:
        if d_low == shortener or d_low.endswith('.' + shortener):
            tiny_url = 1
            break

    # Feature 14: Suspicious keyword occurrences
    matched_keywords = [kw for kw in SUSPICIOUS_KEYWORDS if kw in url_lower]
    keyword_count = len(matched_keywords)

    return {
        'url_length': int(url_length),
        'domain_length': int(domain_length),
        'path_length': int(path_length),
        'dot_count': int(dot_count),
        'slash_count': int(slash_count),
        'hyphen_count': int(hyphen_count),
        'special_char_count': int(special_char_count),
        'has_https': int(has_https),
        'has_ip': int(has_ip),
        'has_at_symbol': int(has_at_symbol),
        'subdomain_count': int(subdomain_count),
        'prefix_suffix_hyphen': int(prefix_suffix_hyphen),
        'tiny_url': int(tiny_url),
        'keyword_count': int(keyword_count)
    }


def get_risk_indicators(features: Dict[str, Any], url: str = "") -> List[str]:
    """
    Returns a human-readable list of risk indicators based on extracted features.
    """
    indicators = []
    if features.get('has_ip') == 1:
        indicators.append("Host is an IP address rather than a registered domain name")
    if features.get('has_at_symbol') == 1:
        indicators.append("Contains '@' symbol which can redirect credentials")
    if features.get('prefix_suffix_hyphen') == 1:
        indicators.append("Domain name contains hyphens commonly used to mimic trusted brands")
    if features.get('tiny_url') == 1:
        indicators.append("Uses a URL shortening service to mask the real destination")
    if features.get('keyword_count', 0) > 0:
        indicators.append(f"Contains {features['keyword_count']} sensitive authentication/urgency keywords")
    if features.get('subdomain_count', 0) >= 2:
        indicators.append(f"Excessive subdomain depth ({features['subdomain_count']} subdomains)")
    if features.get('has_https') == 0:
        indicators.append("Connection lacks TLS/SSL encryption (unencrypted HTTP)")
    if features.get('url_length', 0) > 85:
        indicators.append(f"Abnormally long URL ({features['url_length']} characters)")
    if features.get('dot_count', 0) >= 4:
        indicators.append(f"High dot count ({features['dot_count']} dots) in URL structure")
    return indicators


def extract_features_vector(url: str) -> List[float]:
    """
    Extracts ordered numerical feature vector matching FEATURE_NAMES.
    """
    feat_dict = extract_url_features(url)
    return [float(feat_dict[k]) for k in FEATURE_NAMES]
