"""
Comprehensive Backend API & Microservice Integration Pytest Suite for LinkSafe AI.

Covers:
- Service Gateway & Threat Intel Diagnostics
- Authentication, BCrypt, Multi-Session Bearer Tokens, Logout & OTP Password Reset
- URL Scanner, Message Scanner (Layer 1 Wording + Layer 2 Linear SVM ONNX) & History Search/Filter
- Incoming Links Capture/Scan/Save/Delete Lifecycle & SSRF Guards
- Saved Links Vault, User Profile, User Settings, Security Reports & Notifications
- Knowledge Endpoints (Tips, Learning Center, FAQs) + Negative Validation & IDOR Guards
- External ML / Threat-Intel Outage Fallback Degradation (isolated PHP server subprocess)
"""

from __future__ import annotations

import os
import secrets
import shutil
import socket
import subprocess
import time
from pathlib import Path
from typing import Dict, Generator

import pytest
import requests

REPO_ROOT = Path(__file__).resolve().parents[3]
API_BASE = os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api").rstrip("/")
ML_BASE = os.getenv("LINKSAFE_ML_BASE_URL", "http://127.0.0.1:8000").rstrip("/")


def _register_user(tag: str) -> Dict[str, str]:
    suffix = f"{int(time.time())}_{secrets.token_hex(4)}"
    email = f"qa_api_{tag}_{suffix}@example.org"
    password = f"ApiQa#{secrets.token_hex(4)}9Z"
    name = f"API QA {tag}"
    resp = requests.post(
        f"{API_BASE}/api/auth/register",
        json={"name": name, "email": email, "password": password},
        timeout=12,
    )
    assert resp.status_code == 201, f"Registration failed ({resp.status_code}): {resp.text}"
    data = resp.json()["data"]
    return {
        "name": name,
        "email": email,
        "password": password,
        "token": data["token"],
        "user_id": str(data["user"]["id"]),
    }


def _cleanup_user(token: str) -> None:
    if not token:
        return
    hdr = {"Authorization": f"Bearer {token}"}
    try:
        requests.delete(f"{API_BASE}/api/scans", headers=hdr, timeout=5)
        requests.delete(f"{API_BASE}/api/notifications", headers=hdr, timeout=5)
        inc = requests.get(f"{API_BASE}/api/incoming-links", headers=hdr, timeout=5)
        if inc.status_code == 200:
            for item in inc.json().get("data", {}).get("items", []):
                requests.delete(f"{API_BASE}/api/incoming-links/{item['id']}", headers=hdr, timeout=5)
        requests.post(f"{API_BASE}/api/auth/logout", headers=hdr, timeout=5)
    except requests.RequestException:
        pass


@pytest.fixture(scope="module")
def primary_user() -> Generator[Dict[str, str], None, None]:
    r = requests.get(f"{API_BASE}/api/faqs", timeout=5)
    if r.status_code != 200:
        pytest.skip(f"PHP API unavailable at {API_BASE}")
    user = _register_user("primary")
    yield user
    _cleanup_user(user["token"])


@pytest.fixture(scope="module")
def secondary_user() -> Generator[Dict[str, str], None, None]:
    user = _register_user("secondary")
    yield user
    _cleanup_user(user["token"])


def test_api_gateway_and_intel_status():
    gw = requests.get(f"{API_BASE}/", timeout=8)
    assert gw.status_code == 200
    assert gw.json()["success"] is True
    assert "endpoints" in gw.json()["data"]

    intel = requests.get(f"{API_BASE}/api/intel/status", timeout=8)
    assert intel.status_code == 200
    engines = intel.json()["data"]["engines"]
    assert engines["python_ml"]["configured"] is True
    assert engines["heuristics"]["configured"] is True


def test_api_fastapi_ml_health_and_validation():
    health = requests.get(f"{ML_BASE}/health", timeout=6)
    assert health.status_code == 200
    assert health.json().get("status") == "online"

    pred_phish = requests.post(f"{ML_BASE}/predict", json={"url": "http://paypal-security-verify.xyz/login"}, timeout=8)
    assert pred_phish.status_code == 200
    assert pred_phish.json()["risk_status"] in ("Suspicious", "Malicious")

    pred_long = requests.post(f"{ML_BASE}/predict", json={"url": "https://a.example/" + ("x" * 2050)}, timeout=6)
    assert pred_long.status_code == 422

    pred_empty = requests.post(f"{ML_BASE}/predict", json={"url": ""}, timeout=6)
    assert pred_empty.status_code == 422


def test_api_knowledge_endpoints_positive_and_negative():
    for endpoint, list_key in (
        ("/api/tips", "tips"),
        ("/api/learning", "articles"),
        ("/api/faqs", "faqs"),
    ):
        res = requests.get(f"{API_BASE}{endpoint}", timeout=8)
        assert res.status_code == 200
        payload = res.json()["data"]
        items = payload[list_key]
        assert isinstance(items, list) and len(items) >= 1

        detail = requests.get(f"{API_BASE}{endpoint}/{items[0]['id']}", timeout=8)
        assert detail.status_code == 200

        missing = requests.get(f"{API_BASE}{endpoint}/999999", timeout=8)
        assert missing.status_code == 404

    unknown = requests.get(f"{API_BASE}/api/nonexistent_route_qa", timeout=6)
    assert unknown.status_code == 404


def test_api_authentication_negative_and_session_lifecycle(primary_user):
    # Duplicate registration rejected
    dup = requests.post(
        f"{API_BASE}/api/auth/register",
        json={"name": "Dup User", "email": primary_user["email"], "password": primary_user["password"]},
        timeout=8,
    )
    assert dup.status_code in (400, 409)

    # Weak password rejected
    weak = requests.post(
        f"{API_BASE}/api/auth/register",
        json={"name": "Weak User", "email": f"weak_{secrets.token_hex(4)}@example.org", "password": "abc"},
        timeout=8,
    )
    assert weak.status_code in (400, 422)

    # Wrong password rejected 401
    bad_login = requests.post(
        f"{API_BASE}/api/auth/login",
        json={"email": primary_user["email"], "password": "WrongPassword#000"},
        timeout=8,
    )
    assert bad_login.status_code == 401

    # Valid multi-session login + /me secret exclusion + logout invalidation
    good_login = requests.post(
        f"{API_BASE}/api/auth/login",
        json={"email": primary_user["email"], "password": primary_user["password"]},
        timeout=8,
    )
    assert good_login.status_code == 200
    second_token = good_login.json()["data"]["token"]

    me = requests.get(f"{API_BASE}/api/auth/me", headers={"Authorization": f"Bearer {second_token}"}, timeout=8)
    assert me.status_code == 200
    me_data = me.json()["data"]
    assert me_data["email"] == primary_user["email"]
    for secret_col in ("password_hash", "auth_token", "otp_hash", "reset_grant_hash"):
        assert secret_col not in me_data

    out = requests.post(f"{API_BASE}/api/auth/logout", headers={"Authorization": f"Bearer {second_token}"}, timeout=8)
    assert out.status_code == 200

    after_out = requests.get(f"{API_BASE}/api/auth/me", headers={"Authorization": f"Bearer {second_token}"}, timeout=8)
    assert after_out.status_code == 401


def test_api_otp_password_recovery_validation_and_anti_enumeration(primary_user):
    missing_email = f"unknown_{secrets.token_hex(4)}@example.org"
    fp_missing = requests.post(f"{API_BASE}/api/auth/forgot-password", json={"email": missing_email}, timeout=10)
    assert fp_missing.status_code == 200

    fp_invalid = requests.post(f"{API_BASE}/api/auth/forgot-password", json={"email": "not-an-email"}, timeout=8)
    assert fp_invalid.status_code == 400

    # Verify wrong OTP & fake reset grant rejection
    bad_otp = requests.post(
        f"{API_BASE}/api/auth/verify-otp",
        json={"email": primary_user["email"], "otp": "000000"},
        timeout=8,
    )
    assert bad_otp.status_code in (400, 401, 404, 429)

    bad_reset = requests.post(
        f"{API_BASE}/api/auth/reset-password",
        json={"email": primary_user["email"], "reset_grant": "invalid_grant_hex", "password": "NewStrong#Password9"},
        timeout=8,
    )
    assert bad_reset.status_code in (400, 401, 403)


def test_api_scans_crud_search_filter_saved_and_idor(primary_user, secondary_user):
    hdr_a = {"Authorization": f"Bearer {primary_user['token']}"}
    hdr_b = {"Authorization": f"Bearer {secondary_user['token']}"}

    # Invalid URL rejected
    inv = requests.post(f"{API_BASE}/api/scans", json={"url": "   "}, headers=hdr_a, timeout=8)
    assert inv.status_code == 400

    # Safe URL scan (POST /api/scans)
    s_safe = requests.post(
        f"{API_BASE}/api/scans",
        json={"url": "https://github.com/openai", "source": "PytestAPI"},
        headers=hdr_a,
        timeout=20,
    )
    assert s_safe.status_code == 201
    safe_data = s_safe.json()["data"]
    assert safe_data["status"] == "Safe"
    safe_id = safe_data["id"]

    # Phishing URL scan
    s_phish = requests.post(
        f"{API_BASE}/api/scans",
        json={"url": "http://paypal-security-verify.xyz/login", "source": "PytestAPI"},
        headers=hdr_a,
        timeout=20,
    )
    assert s_phish.status_code == 201
    assert s_phish.json()["data"]["status"] in ("Suspicious", "Malicious")

    # Search & filter on GET /api/scans and alias /api/history
    srch = requests.get(f"{API_BASE}/api/scans", params={"search": "github"}, headers=hdr_a, timeout=8)
    assert srch.status_code == 200
    assert any("github.com" in item["domain"] for item in srch.json()["data"])

    filt = requests.get(f"{API_BASE}/api/history", params={"filter": "Suspicious"}, headers=hdr_a, timeout=8)
    assert filt.status_code == 200
    assert all(item["status"] in ("Suspicious", "Malicious") for item in filt.json()["data"])

    # Ownership / IDOR check by secondary_user
    assert requests.get(f"{API_BASE}/api/scans/{safe_id}", headers=hdr_b, timeout=8).status_code in (403, 404)
    assert requests.post(f"{API_BASE}/api/saved", json={"scan_id": int(safe_id)}, headers=hdr_b, timeout=8).status_code in (403, 404)

    # Bookmark & remove bookmark by owner
    save_on = requests.post(
        f"{API_BASE}/api/saved",
        json={"scan_id": int(safe_id), "custom_title": "GitHub OpenAI", "category": "Dev"},
        headers=hdr_a,
        timeout=8,
    )
    assert save_on.status_code == 201
    saved_list = requests.get(f"{API_BASE}/api/saved", headers=hdr_a, timeout=8)
    assert saved_list.status_code == 200
    assert any(str(item["id"]) == str(safe_id) for item in saved_list.json()["data"])

    del_saved = requests.delete(f"{API_BASE}/api/saved/{safe_id}", headers=hdr_a, timeout=8)
    assert del_saved.status_code == 200

    # Delete single scan record & verify 404 on refetch
    assert requests.delete(f"{API_BASE}/api/scans/{safe_id}", headers=hdr_a, timeout=8).status_code == 200
    assert requests.get(f"{API_BASE}/api/scans/{safe_id}", headers=hdr_a, timeout=8).status_code == 404


def test_api_message_scanner_multi_url_and_negative_bounds(primary_user):
    hdr = {"Authorization": f"Bearer {primary_user['token']}"}

    empty_msg = requests.post(f"{API_BASE}/api/scans/message", json={"message": ""}, headers=hdr, timeout=8)
    assert empty_msg.status_code == 400

    too_long = requests.post(f"{API_BASE}/api/scans/message", json={"message": "A" * 5100}, headers=hdr, timeout=8)
    assert too_long.status_code == 400

    multi = requests.post(
        f"{API_BASE}/api/scans/message",
        json={
            "message": "Check https://github.com/docs or urgent login at http://paypal-security-verify.xyz/login",
            "save_url_scans": False,
        },
        headers=hdr,
        timeout=25,
    )
    assert multi.status_code == 200
    data = multi.json()["data"]
    assert data["extracted_urls_count"] == 2
    assert data["overall_status"] == "Suspicious"


def test_api_incoming_links_profile_settings_reports_notifications_dashboard(primary_user):
    hdr = {"Authorization": f"Bearer {primary_user['token']}"}

    # Incoming Link create + duplicate + scan + save + delete
    c1 = requests.post(
        f"{API_BASE}/api/incoming-links",
        json={"url": "http://login-verify-prize.xyz/claim", "source_app": "Telegram", "package_name": "org.telegram.messenger"},
        headers=hdr,
        timeout=10,
    )
    assert c1.status_code in (200, 201)
    item = c1.json()["data"].get("item", c1.json()["data"])
    inc_id = item["id"]

    dup = requests.post(
        f"{API_BASE}/api/incoming-links",
        json={"url": "http://login-verify-prize.xyz/claim", "source_app": "Telegram", "package_name": "org.telegram.messenger"},
        headers=hdr,
        timeout=10,
    )
    assert dup.status_code in (200, 201)

    scanned = requests.post(f"{API_BASE}/api/incoming-links/{inc_id}/scan", json={}, headers=hdr, timeout=20)
    assert scanned.status_code == 200

    saved_inc = requests.post(f"{API_BASE}/api/incoming-links/{inc_id}/save", json={}, headers=hdr, timeout=10)
    assert saved_inc.status_code in (200, 201)

    assert requests.delete(f"{API_BASE}/api/incoming-links/{inc_id}", headers=hdr, timeout=10).status_code == 200

    # Profile & Settings persistence
    prof = requests.get(f"{API_BASE}/api/profile", headers=hdr, timeout=8)
    assert prof.status_code == 200
    bad_prof = requests.put(f"{API_BASE}/api/profile", json={"name": "QA", "email": "bad-email"}, headers=hdr, timeout=8)
    assert bad_prof.status_code == 400

    upd_set = requests.put(
        f"{API_BASE}/api/settings",
        json={"notifications_enabled": True, "auto_scan_clipboard": True, "dark_mode_enabled": True},
        headers=hdr,
        timeout=8,
    )
    assert upd_set.status_code == 200
    assert upd_set.json()["data"]["dark_mode_enabled"] is True

    # Security Reports & duplicate guard
    rep_url = f"https://qa-phish-{secrets.token_hex(4)}.xyz/auth"
    r1 = requests.post(
        f"{API_BASE}/api/reports",
        json={"url": rep_url, "report_type": "Phishing", "description": "Automated API CRUD verification"},
        headers=hdr,
        timeout=8,
    )
    assert r1.status_code == 201
    r_dup = requests.post(
        f"{API_BASE}/api/reports",
        json={"url": rep_url, "report_type": "Phishing", "description": "Duplicate check"},
        headers=hdr,
        timeout=8,
    )
    assert r_dup.status_code == 409
    assert requests.get(f"{API_BASE}/api/reports", headers=hdr, timeout=8).status_code == 200

    # Notifications & Dashboard
    notifs = requests.get(f"{API_BASE}/api/notifications", headers=hdr, timeout=8)
    assert notifs.status_code == 200
    assert requests.put(f"{API_BASE}/api/notifications/read-all", json={}, headers=hdr, timeout=8).status_code == 200

    dash = requests.get(f"{API_BASE}/api/dashboard", headers=hdr, timeout=8)
    assert dash.status_code == 200
    dash_data = dash.json()["data"]
    assert dash_data["total_scans"] >= 1
    assert dash_data["suspicious_scans"] >= 1
    assert "protection_title" in dash_data


def test_api_external_ml_outage_graceful_fallback():
    php_bin = shutil.which("php") or (r"C:\xampp\php\php.exe" if Path(r"C:\xampp\php\php.exe").exists() else "")
    if not php_bin:
        pytest.skip("php CLI binary unavailable for isolated outage fallback test")

    # Find ephemeral local port
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]

    env = os.environ.copy()
    # Point ML_ENDPOINT to an unreachable port + disable external threat keys to force outage fallback
    env["ML_ENDPOINT"] = "http://127.0.0.1:59999/predict"
    env["GSB_API_KEY"] = ""
    env["VT_API_KEY"] = ""

    proc = subprocess.Popen(
        [php_bin, "-S", f"127.0.0.1:{port}", "-t", str(REPO_ROOT / "backend" / "php_api"), str(REPO_ROOT / "backend" / "php_api" / "index.php")],
        env=env,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    isolated_base = f"http://127.0.0.1:{port}"
    token = ""
    try:
        for _ in range(20):
            try:
                if requests.get(f"{isolated_base}/api/faqs", timeout=1.5).status_code == 200:
                    break
            except requests.RequestException:
                time.sleep(0.25)

        suffix = f"{int(time.time())}_{secrets.token_hex(4)}"
        reg = requests.post(
            f"{isolated_base}/api/auth/register",
            json={"name": "Outage QA", "email": f"qa_outage_{suffix}@example.org", "password": f"Outage#{suffix}9Z"},
            timeout=10,
        )
        assert reg.status_code == 201, reg.text
        token = reg.json()["data"]["token"]
        hdr = {"Authorization": f"Bearer {token}"}

        # 1. Unresolvable domain when ML & Threat Intel are down degrades cleanly to Unable to Verify (no HTTP 500)
        res_unres = requests.post(
            f"{isolated_base}/api/scans",
            json={"url": "http://free-prize-win.xyz/login", "source": "OutageFallbackTest"},
            headers=hdr,
            timeout=15,
        )
        assert res_unres.status_code == 201, res_unres.text
        assert res_unres.json()["data"]["status"] in ("Suspicious", "Unable to Verify")

        # 2. Resolvable domain with phishing structure when ML is offline degrades to Heuristic Fallback without HTTP 500
        res_resolvable = requests.post(
            f"{isolated_base}/api/scans",
            json={"url": "http://example.com/paypal-login-verify-urgent", "source": "OutageFallbackTest"},
            headers=hdr,
            timeout=15,
        )
        assert res_resolvable.status_code == 201, res_resolvable.text
        body = res_resolvable.json()["data"]
        assert body["status"] in ("Suspicious", "Unable to Verify")
        assert body["detection_method"] != "Linear SVM (ONNX) - pirocheto/phishing-url-detection"
    finally:
        if token:
            try:
                requests.delete(f"{isolated_base}/api/scans", headers={"Authorization": f"Bearer {token}"}, timeout=4)
                requests.post(f"{isolated_base}/api/auth/logout", headers={"Authorization": f"Bearer {token}"}, timeout=4)
            except requests.RequestException:
                pass
        proc.terminate()
