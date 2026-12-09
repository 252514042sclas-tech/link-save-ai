"""
LinkSafe AI - Universal URL Feature Extraction & Explainable AI Module
Extracts base 14 ML features (preserving Decision Tree / dataset compatibility)
plus extended Unusual URL Detection, Lookalike, Obfuscation, Entropy, SSRF,
and offline Dark Web (.onion) format features without external network access.
"""

import ipaddress
import math
import re
from collections import Counter
from typing import Any, Dict, List, Optional, Tuple
from urllib.parse import unquote, urlparse

# Preserved 14-feature order used by existing trainer & schema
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

# Known URL shortener services
TINY_URL_SERVICES = {
    'bit.ly', 'tinyurl.com', 't.co', 'goo.gl', 'ow.ly', 'is.gd', 'v.gd',
    'buff.ly', 'rebrand.ly', 'adf.ly', 'tiny.cc', 'shorturl.at',
    'cutt.ly', 'rb.gy', 'bit.do', 'short.io', 'clck.ru', 's.id'
}

# Suspicious lexical trigger tokens
SUSPICIOUS_KEYWORDS = [
    'login', 'verify', 'update', 'account', 'secure', 'bank',
    'free', 'win', 'prize', 'claim', 'bonus', 'crypto', 'airdrop',
    'wallet', 'signin', 'authenticate', 'billing', 'password',
    'webscr', 'alert', 'confirm', 'support', 'recover', 'token',
    'suspend', 'urgent', 'unlock', 'kyc', 'refund'
]

# High-risk / frequently abused TLDs vs uncommon/unusual extensions
HIGH_RISK_TLDS = {
    'xyz', 'top', 'club', 'tk', 'ml', 'ga', 'cf', 'gq',
    'buzz', 'work', 'loan', 'zip', 'mov', 'icu', 'cfd', 'pw'
}

UNUSUAL_TLDS = HIGH_RISK_TLDS | {
    'click', 'link', 'online', 'site', 'live', 'surf', 'cc', 'ws', 'biz', 'info'
}

STANDARD_COMMON_TLDS = {
    'com', 'org', 'net', 'edu', 'gov', 'mil', 'int', 'in', 'uk', 'us',
    'ca', 'au', 'de', 'fr', 'jp', 'io', 'dev', 'app', 'ai', 'co', 'me'
}

# Known high-value target brands for lookalike / typosquatting detection
PROTECTED_BRANDS = {
    'paypal': 'paypal.com',
    'google': 'google.com',
    'microsoft': 'microsoft.com',
    'apple': 'apple.com',
    'amazon': 'amazon.com',
    'netflix': 'netflix.com',
    'facebook': 'facebook.com',
    'instagram': 'instagram.com',
    'whatsapp': 'whatsapp.com',
    'telegram': 'telegram.org',
    'github': 'github.com',
    'linkedin': 'linkedin.com',
    'wellsfargo': 'wellsfargo.com',
    'bankofamerica': 'bankofamerica.com',
    'chase': 'chase.com',
    'hdfcbank': 'hdfcbank.com',
    'icicibank': 'icicibank.com',
    'sbi': 'onlinesbi.sbi',
    'coinbase': 'coinbase.com',
    'binance': 'binance.com',
    'dropbox': 'dropbox.com',
    'adobe': 'adobe.com'
}

IPV4_PATTERN = re.compile(r'\b(?:\d{1,3}\.){3}\d{1,3}\b')
ONION_V2_PATTERN = re.compile(r'^[a-z2-7]{16}$')
ONION_V3_PATTERN = re.compile(r'^[a-z2-7]{56}$')
SPECIAL_CHARACTERS = set('-=@_?&!%+$*~#')

COMPOUND_TLDS = (
    '.co.uk', '.com.au', '.co.jp', '.com.br', '.net.in', '.gov.in',
    '.org.uk', '.edu.in', '.co.in', '.net.vn', '.com.vn', '.org.in',
    '.ac.uk', '.gc.ca', '.gov.uk', '.fed.us', '.co.za', '.com.sg',
    '.com.mx', '.com.tr', '.ac.in'
)


def _shannon_entropy(text: str) -> float:
    if not text:
        return 0.0
    counts = Counter(text)
    length = len(text)
    return round(-sum((c / length) * math.log2(c / length) for c in counts.values()), 3)


def _levenshtein(a: str, b: str) -> int:
    if a == b:
        return 0
    if not a:
        return len(b)
    if not b:
        return len(a)
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        curr = [i]
        for j, cb in enumerate(b, 1):
            cost = 0 if ca == cb else 1
            curr.append(min(curr[-1] + 1, prev[j] + 1, prev[j - 1] + cost))
        prev = curr
    return prev[-1]


def _normalize_homoglyphs(label: str) -> str:
    s = label.lower()
    s = s.replace('rn', 'm').replace('vv', 'w')
    trans = str.maketrans({'0': 'o', '1': 'l', '3': 'e', '4': 'a', '5': 's', '7': 't', '@': 'a', '$': 's'})
    return s.translate(trans)


def _extract_registered_label(clean_domain: str) -> Tuple[str, str]:
    """Returns (registrable_domain, main_sld_label)."""
    if not clean_domain:
        return "", ""
    for ctld in COMPOUND_TLDS:
        if clean_domain.endswith(ctld):
            prefix = clean_domain[:-len(ctld)].strip('.')
            parts = prefix.split('.') if prefix else []
            sld = parts[-1] if parts else ""
            reg = f"{sld}{ctld}" if sld else clean_domain
            return reg, sld
    parts = [p for p in clean_domain.split('.') if p]
    if len(parts) >= 2:
        return f"{parts[-2]}.{parts[-1]}", parts[-2]
    return clean_domain, parts[0] if parts else ""


def inspect_ip_and_ssrf(host: str) -> Dict[str, Any]:
    """Checks literal IPv4, IPv6, decimal, hex, and octal obfuscated IPs for SSRF/private space."""
    clean_host = host.strip().strip('[]').lower()
    is_ip = False
    is_private = False
    ip_type = None

    # 1. Standard IPv4 / IPv6
    try:
        ip_obj = ipaddress.ip_address(clean_host)
        is_ip = True
        ip_type = "IPv6" if ip_obj.version == 6 else "IPv4"
        is_private = (
            ip_obj.is_private
            or ip_obj.is_loopback
            or ip_obj.is_link_local
            or ip_obj.is_reserved
            or ip_obj.is_multicast
            or ip_obj.is_unspecified
        )
    except ValueError:
        pass

    # 2. Integer / hex / octal obfuscated IPv4 host (e.g. 2130706433 or 0x7f000001)
    is_obfuscated_ip = False
    if not is_ip and re.fullmatch(r'(?:0x[0-9a-f]+|\d{7,10})', clean_host):
        try:
            val = int(clean_host, 16) if clean_host.startswith('0x') else int(clean_host, 10)
            if 0 <= val <= 0xFFFFFFFF:
                ip_obj = ipaddress.ip_address(val)
                is_ip = True
                is_obfuscated_ip = True
                ip_type = "Obfuscated IPv4"
                is_private = ip_obj.is_private or ip_obj.is_loopback or ip_obj.is_link_local or ip_obj.is_reserved
        except ValueError:
            pass

    if not is_ip and IPV4_PATTERN.search(clean_host):
        is_ip = True
        ip_type = "IPv4"

    return {
        "is_ip": is_ip,
        "is_private_ip": is_private,
        "is_obfuscated_ip": is_obfuscated_ip,
        "ip_type": ip_type
    }


def inspect_protocol_and_darkweb(raw_url: str) -> Dict[str, Any]:
    """
    Offline inspection of protocol and dark-web (.onion) formats.
    NEVER initiates Tor or dark-web network connections.
    """
    trimmed = raw_url.strip()
    scheme_match = re.match(r'^([a-zA-Z][a-zA-Z0-9+.-]*):', trimmed)
    scheme = scheme_match.group(1).lower() if scheme_match else ""
    has_explicit_scheme = bool(scheme_match) and (
        scheme in {'http', 'https', 'ftp', 'ftps', 'tor', 'file', 'javascript', 'data', 'about', 'chrome'}
        or '://' in trimmed.split('/')[0]
    )

    # Check non-web protocols before normalizing
    if has_explicit_scheme and scheme not in {'http', 'https'}:
        parsed = urlparse(trimmed if '://' in trimmed else f"unsupported://{trimmed}")
        host = (parsed.netloc or "").split(':')[0].lower()
        is_onion = host.endswith('.onion')
        return {
            "is_onion": is_onion,
            "onion_version": _classify_onion_label(host) if is_onion else None,
            "is_unsupported_protocol": True,
            "scheme": scheme
        }

    normalized = trimmed if re.match(r'^https?://', trimmed, re.IGNORECASE) else f"https://{trimmed}"
    parsed = urlparse(normalized)
    host = (parsed.netloc or "").split('@')[-1].split(':')[0].lower()
    if host.endswith('.onion'):
        return {
            "is_onion": True,
            "onion_version": _classify_onion_label(host),
            "is_unsupported_protocol": False,
            "scheme": scheme or "http"
        }

    return {
        "is_onion": False,
        "onion_version": None,
        "is_unsupported_protocol": False,
        "scheme": scheme or "https"
    }


def _classify_onion_label(host: str) -> str:
    label = host[:-len('.onion')].split('.')[-1] if host.endswith('.onion') else ""
    if ONION_V3_PATTERN.match(label):
        return "v3 (56-char Onion service format)"
    if ONION_V2_PATTERN.match(label):
        return "v2 (16-char legacy Onion format)"
    return "unrecognized/malformed .onion label"


def _detect_lookalike(clean_domain: str, reg_domain: str, sld: str) -> Dict[str, Any]:
    """Detects brand lookalikes, typosquatting, homoglyphs, and brand-in-subdomain spoofing."""
    lookalike_target = None
    brand_in_subdomain = 0

    if not clean_domain or not sld:
        return {"lookalike_target": None, "brand_in_subdomain": 0}

    norm_sld = _normalize_homoglyphs(sld)
    subdomain_part = clean_domain[:-len(reg_domain)].strip('.') if reg_domain and clean_domain.endswith(reg_domain) else ""

    for brand, official_domain in PROTECTED_BRANDS.items():
        if reg_domain == official_domain or reg_domain.endswith('.' + official_domain):
            continue
        # Special case: paypal.com vs paypal.co.uk etc. - match base SLD
        official_sld = official_domain.split('.')[0]
        if sld == official_sld:
            # Same brand name on a different TLD (e.g. paypal.xyz) -> suspicious if high risk or hyphenated
            if clean_domain != official_domain:
                lookalike_target = official_domain
                break

        # Subdomain impersonation (e.g. paypal.com.attacker.xyz or login.microsoft.verify.tk)
        if subdomain_part and (brand in subdomain_part or official_domain in subdomain_part):
            brand_in_subdomain = 1
            lookalike_target = official_domain
            break

        # Brand keyword embedded with hyphens inside a non-official domain (e.g. paypal-security-verify.xyz)
        if len(brand) >= 5 and brand in sld and sld != official_sld:
            lookalike_target = official_domain
            break

        # Homoglyph / edit distance typosquatting (check full SLD and hyphen-separated tokens)
        candidates = [norm_sld] + [_normalize_homoglyphs(tok) for tok in sld.split('-') if len(tok) >= 4]
        matched_lookalike = False
        for cand in candidates:
            if len(brand) >= 5 and abs(len(cand) - len(brand)) <= 2:
                dist = _levenshtein(cand, brand)
                if dist <= 1 or (len(brand) >= 7 and dist <= 2):
                    lookalike_target = official_domain
                    matched_lookalike = True
                    break
        if matched_lookalike:
            break

    return {
        "lookalike_target": lookalike_target,
        "brand_in_subdomain": brand_in_subdomain
    }


def extract_url_features(url: str) -> Dict[str, Any]:
    """
    Extracts all 14 base numerical features plus rich Unusual URL & XAI features.
    Note: The Linear SVM ONNX model receives only the raw URL string tensor.
    These features power Explainable AI (XAI) and multi-indicator validation.
    """
    if not isinstance(url, str):
        url = str(url) if url is not None else ""

    url_clean = url.strip()
    url_lower = url_clean.lower()

    if not (url_lower.startswith('http://') or url_lower.startswith('https://')):
        parsed = urlparse('https://' + url_lower)
        has_https = 0
    else:
        parsed = urlparse(url_lower)
        has_https = 1 if parsed.scheme == 'https' else 0

    netloc = parsed.netloc or ''
    host_with_port = netloc.split('@')[-1]
    port = None
    if ':' in host_with_port and not host_with_port.endswith(']'):
        raw_domain, port_str = host_with_port.split(':', 1)
        if port_str.isdigit():
            port = int(port_str)
    else:
        raw_domain = host_with_port.strip('[]')

    path = parsed.path or ''
    query = parsed.query or ''
    clean_domain = re.sub(r'^www\d*\.', '', raw_domain.lower())
    reg_domain, sld = _extract_registered_label(clean_domain)
    tld = clean_domain.split('.')[-1] if '.' in clean_domain else ''

    # Base 14 metrics
    url_length = len(url_clean)
    domain_length = len(clean_domain) if clean_domain else len(raw_domain)
    path_length = len(path)
    dot_count = url_clean.count('.')
    slash_count = url_clean.count('/')
    hyphen_count = url_clean.count('-')
    special_char_count = sum(1 for c in url_clean if c in SPECIAL_CHARACTERS)

    ip_info = inspect_ip_and_ssrf(raw_domain)
    has_ip = 1 if ip_info["is_ip"] else 0
    has_at_symbol = 1 if '@' in url_clean else 0

    if has_ip == 1:
        subdomain_count = 0
    else:
        matched_ctld = False
        sub_eval = clean_domain
        subdomain_count = 0
        for ctld in COMPOUND_TLDS:
            if sub_eval.endswith(ctld):
                sub_eval = sub_eval[:-len(ctld)]
                subdomain_count = sub_eval.count('.')
                matched_ctld = True
                break
        if not matched_ctld:
            dots_in_domain = clean_domain.count('.')
            subdomain_count = max(0, dots_in_domain - 1) if dots_in_domain > 1 else 0

    prefix_suffix_hyphen = 1 if '-' in clean_domain else 0

    tiny_url = 0
    d_low = raw_domain.lower()
    for shortener in TINY_URL_SERVICES:
        if d_low == shortener or d_low.endswith('.' + shortener):
            tiny_url = 1
            break

    matched_keywords = []
    for kw in SUSPICIOUS_KEYWORDS:
        if re.search(rf'(?:^|[^a-z0-9]){re.escape(kw)}(?:$|[^a-z0-9])', url_lower) or kw in sld:
            matched_keywords.append(kw)
    keyword_count = len(matched_keywords)

    # Extended Unusual URL Detection metrics
    domain_entropy = _shannon_entropy(sld)
    alpha_chars = [c for c in sld if c.isalpha()]
    vowel_count = sum(1 for c in alpha_chars if c in 'aeiou')
    vowel_ratio = round(vowel_count / len(alpha_chars), 3) if alpha_chars else 0.0
    digit_ratio = round(sum(1 for c in sld if c.isdigit()) / len(sld), 3) if sld else 0.0
    has_consonant_cluster = bool(re.search(r'[bcdfghjklmnpqrstvwxyz]{5,}', sld))
    is_random_domain = int(
        has_ip == 0 and len(sld) >= 10 and (
            (domain_entropy >= 3.6 and (vowel_ratio < 0.22 or has_consonant_cluster))
            or (digit_ratio >= 0.35 and len(sld) >= 10)
        )
    )

    percent_encoded_count = len(re.findall(r'%[0-9a-fA-F]{2}', url_clean))
    has_punycode = 1 if 'xn--' in raw_domain.lower() else 0
    has_double_slash_redirect = 1 if '//' in path else 0
    has_obfuscation = int(
        percent_encoded_count >= 3
        or has_punycode == 1
        or has_double_slash_redirect == 1
        or ip_info["is_obfuscated_ip"]
        or ('@' in netloc)
    )

    decoded_changed = unquote(url_clean) != url_clean
    unusual_port = port is not None and port not in (80, 443)
    has_risky_tld = tld in HIGH_RISK_TLDS
    has_unusual_tld = tld in UNUSUAL_TLDS or (bool(tld) and tld not in STANDARD_COMMON_TLDS and len(tld) > 3)

    lookalike_info = _detect_lookalike(clean_domain, reg_domain, sld)

    unusual_signals = 0
    if url_length > 85:
        unusual_signals += 1
    if is_random_domain:
        unusual_signals += 1
    if subdomain_count >= 2:
        unusual_signals += 1
    if has_risky_tld:
        unusual_signals += 1
    if has_ip:
        unusual_signals += 1
    if has_obfuscation:
        unusual_signals += 1
    if tiny_url:
        unusual_signals += 1
    if lookalike_info["lookalike_target"]:
        unusual_signals += 1
    if prefix_suffix_hyphen:
        unusual_signals += 1
    if unusual_port:
        unusual_signals += 1
    if keyword_count >= 2:
        unusual_signals += 1

    return {
        # Base 14 schema features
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
        'keyword_count': int(keyword_count),
        # Extended Unusual URL & XAI telemetry
        'is_https': bool(has_https == 1),
        'tld': tld,
        'registered_domain': reg_domain,
        'has_risky_tld': bool(has_risky_tld),
        'has_unusual_tld': bool(has_unusual_tld),
        'is_private_ip': bool(ip_info["is_private_ip"]),
        'is_obfuscated_ip': bool(ip_info["is_obfuscated_ip"]),
        'domain_entropy': domain_entropy,
        'is_random_domain': int(is_random_domain),
        'percent_encoded_count': int(percent_encoded_count),
        'has_punycode': int(has_punycode),
        'has_double_slash_redirect': int(has_double_slash_redirect),
        'has_obfuscation': int(has_obfuscation),
        'decoded_changed': bool(decoded_changed),
        'unusual_port': port if unusual_port else None,
        'lookalike_target': lookalike_info["lookalike_target"],
        'brand_in_subdomain': int(lookalike_info["brand_in_subdomain"]),
        'matched_keywords': matched_keywords,
        'query_length': len(query),
        'unusual_signal_count': int(unusual_signals)
    }


def get_risk_indicators(features: Dict[str, Any], url: str = "") -> List[str]:
    """
    Generates factual Explainable AI (XAI) indicators strictly from verified extracted features.
    """
    indicators: List[str] = []

    if features.get('is_private_ip'):
        indicators.append("Target points to a private, loopback, or reserved IP range (SSRF risk)")
    elif features.get('is_obfuscated_ip'):
        indicators.append("Uses an obfuscated numeric/hex IP address instead of a normal domain")
    elif features.get('has_ip') == 1:
        indicators.append("IP address used instead of a normal domain name")

    if features.get('lookalike_target'):
        indicators.append(f"Domain resembles a known website ({features['lookalike_target']})")

    if features.get('brand_in_subdomain') == 1:
        indicators.append("Suspicious subdomain places a known brand name outside the actual root domain")
    elif features.get('subdomain_count', 0) >= 2:
        indicators.append(f"Suspicious subdomain depth ({features['subdomain_count']} subdomains)")

    if features.get('is_random_domain') == 1:
        indicators.append(f"Random-looking domain pattern detected (entropy {features.get('domain_entropy')})")

    if features.get('tiny_url') == 1:
        indicators.append("Uses a URL shortener that masks the real destination")

    if features.get('has_punycode') == 1:
        indicators.append("Internationalized punycode ('xn--') domain may conceal lookalike characters")

    if features.get('has_at_symbol') == 1:
        indicators.append("Contains '@' authority trick that can obscure the true destination host")

    if features.get('has_double_slash_redirect') == 1:
        indicators.append("Unusual '//' redirect pattern found inside URL path")

    if features.get('percent_encoded_count', 0) >= 3:
        indicators.append(f"Heavy URL percent-encoding detected ({features['percent_encoded_count']} encoded sequences)")

    if features.get('unusual_port'):
        indicators.append(f"Uses unusual non-standard web port :{features['unusual_port']}")

    if features.get('has_risky_tld'):
        indicators.append(f"Unusual high-risk domain extension (.{features.get('tld')})")

    matched_kw = features.get('matched_keywords') or []
    if matched_kw:
        shown = ", ".join(matched_kw[:4])
        indicators.append(f"Suspicious keyword(s) found: {shown}")

    if features.get('prefix_suffix_hyphen') == 1:
        indicators.append("Hyphenated domain structure detected")

    if features.get('url_length', 0) > 85:
        indicators.append(f"Unusually long URL structure ({features['url_length']} characters)")

    if features.get('has_https') == 0 and url:
        indicators.append("Uses unencrypted HTTP instead of HTTPS")

    return indicators


def extract_features_vector(url: str) -> List[float]:
    """Extracts ordered 14-feature vector matching FEATURE_NAMES."""
    feat_dict = extract_url_features(url)
    return [float(feat_dict[k]) for k in FEATURE_NAMES]
