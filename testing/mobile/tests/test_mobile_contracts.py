"""
Executable Android Contract, Manifest Security, Gradle Unit Suite & Backend Parity Tests.
Runs cleanly both in local development and headless GitHub Actions runners without an emulator.
"""

from __future__ import annotations

import os
import re
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

import pytest
import requests

REPO_ROOT = Path(__file__).resolve().parents[3]
ANDROID_MANIFEST = REPO_ROOT / "app" / "src" / "main" / "AndroidManifest.xml"
ANDROID_GRADLE = REPO_ROOT / "app" / "build.gradle.kts"
API_SERVICE_KT = REPO_ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "linksaveai" / "data" / "ApiService.kt"
PHP_INDEX = REPO_ROOT / "backend" / "php_api" / "index.php"
API_BASE_URL = os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api").rstrip("/")


@pytest.mark.contracts
def test_android_manifest_security_and_notification_listener():
    xml_root = ET.parse(ANDROID_MANIFEST).getroot()
    ns = "{http://schemas.android.com/apk/res/android}"

    perms = {el.attrib.get(f"{ns}name") for el in xml_root.findall("uses-permission")}
    assert "android.permission.INTERNET" in perms
    assert "android.permission.POST_NOTIFICATIONS" in perms
    assert "android.permission.VIBRATE" in perms
    assert "android.permission.RECEIVE_SENSITIVE_NOTIFICATIONS" in perms

    app_el = xml_root.find("application")
    assert app_el is not None
    assert app_el.attrib.get(f"{ns}allowBackup") == "false"
    assert app_el.attrib.get(f"{ns}usesCleartextTraffic") == "false"

    services = app_el.findall("service")
    notif_services = [s for s in services if s.attrib.get(f"{ns}name", "").endswith("LinkSafeNotificationService")]
    assert len(notif_services) == 1
    assert notif_services[0].attrib.get(f"{ns}permission") == "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"


@pytest.mark.contracts
def test_android_gradle_build_config_and_junit_presence():
    content = ANDROID_GRADLE.read_text(encoding="utf-8")
    assert 'applicationId = "com.example.linksaveai"' in content
    assert "minSdk = 24" in content
    test_dir = REPO_ROOT / "app" / "src" / "test" / "java" / "com" / "example" / "linksaveai"
    unit_files = {p.name for p in test_dir.glob("*.kt")}
    for expected in [
        "MessageRiskEvaluatorTest.kt",
        "NotificationScamPolicyTest.kt",
        "OtpPasswordResetModelsTest.kt",
        "SecurityFixesUnitTest.kt",
        "UrlExtractorTest.kt",
    ]:
        assert expected in unit_files, f"Missing expected unit suite {expected}"


@pytest.mark.contracts
def test_mobile_api_service_matches_php_router_endpoints():
    kt_src = API_SERVICE_KT.read_text(encoding="utf-8")
    php_src = PHP_INDEX.read_text(encoding="utf-8")
    required_routes = [
        "api/auth/register",
        "api/auth/login",
        "api/auth/logout",
        "api/auth/forgot-password",
        "api/auth/verify-otp",
        "api/auth/reset-password",
        "api/scans",
        "api/scans/message",
        "api/saved",
        "api/profile",
        "api/settings",
        "api/reports",
        "api/notifications",
        "api/incoming-links",
    ]
    for route in required_routes:
        assert route in kt_src, f"Android ApiService missing route {route}"
        assert route in php_src or route.split("/")[1] in php_src, f"PHP router missing route group for {route}"


@pytest.mark.contracts
def test_mobile_message_scanner_five_mandatory_accuracy_scenarios(ephemeral_mobile_user, test_messages_data):
    headers = {"Authorization": f"Bearer {ephemeral_mobile_user['token']}"}
    by_id = {s["id"]: s for s in test_messages_data["scenarios"]}

    # Scenario A: Normal without URL -> Low Risk
    res_a = requests.post(
        f"{API_BASE_URL}/api/scans/message",
        json={"message": by_id["MSG-A"]["message"], "save_url_scans": False},
        headers=headers,
        timeout=25,
    )
    assert res_a.status_code == 200
    data_a = res_a.json()["data"]
    assert data_a["overall_status"] == "Low Risk"
    assert data_a["message_risk_level"] == "Low"
    assert data_a["extracted_urls_count"] == 0

    # Scenario B: High risk wording + example.com -> Suspicious (NOT overridden to Safe)
    res_b = requests.post(
        f"{API_BASE_URL}/api/scans/message",
        json={"message": by_id["MSG-B"]["message"], "save_url_scans": False},
        headers=headers,
        timeout=25,
    )
    assert res_b.status_code == 200
    data_b = res_b.json()["data"]
    assert data_b["overall_status"] == "Suspicious"
    assert data_b["message_risk_level"] == "High"
    assert data_b["extracted_urls_count"] == 1
    assert "Demonstration" in data_b["url_results"][0]["verification_status"]

    # Scenario C: Prize scam without URL -> Layer 1 still runs
    res_c = requests.post(
        f"{API_BASE_URL}/api/scans/message",
        json={"message": by_id["MSG-C"]["message"], "save_url_scans": False},
        headers=headers,
        timeout=25,
    )
    assert res_c.status_code == 200
    data_c = res_c.json()["data"]
    assert data_c["extracted_urls_count"] == 0
    assert data_c["message_risk_level"] in ("Medium", "High")
    assert len(data_c["message_warnings"]) >= 1

    # Scenario D: Normal wording + example.com -> Unable to Verify
    res_d = requests.post(
        f"{API_BASE_URL}/api/scans/message",
        json={"message": by_id["MSG-D"]["message"], "save_url_scans": False},
        headers=headers,
        timeout=25,
    )
    assert res_d.status_code == 200
    data_d = res_d.json()["data"]
    assert data_d["overall_status"] == "Unable to Verify"

    # Scenario E: Benign wording + suspicious URL -> Suspicious
    res_e = requests.post(
        f"{API_BASE_URL}/api/scans/message",
        json={"message": by_id["MSG-E"]["message"], "save_url_scans": False},
        headers=headers,
        timeout=25,
    )
    assert res_e.status_code == 200
    data_e = res_e.json()["data"]
    assert data_e["overall_status"] == "Suspicious"


@pytest.mark.contracts
def test_mobile_incoming_link_capture_scan_and_delete_lifecycle(ephemeral_mobile_user):
    headers = {"Authorization": f"Bearer {ephemeral_mobile_user['token']}"}

    # 1. Capture from simulated Gmail notification
    create_res = requests.post(
        f"{API_BASE_URL}/api/incoming-links",
        json={
            "url": "http://facebook-security-check.example.com/login",
            "source_app": "Gmail",
            "package_name": "com.google.android.gm",
        },
        headers=headers,
        timeout=15,
    )
    assert create_res.status_code in (200, 201), create_res.text
    item = create_res.json()["data"]["item"] if "item" in create_res.json()["data"] else create_res.json()["data"]
    inc_id = item["id"]

    # 2. Trigger Scan via Linear SVM ONNX
    scan_res = requests.post(
        f"{API_BASE_URL}/api/incoming-links/{inc_id}/scan",
        json={},
        headers=headers,
        timeout=25,
    )
    assert scan_res.status_code == 200, scan_res.text
    scanned = scan_res.json()["data"]
    scanned_obj = scanned.get("item", scanned)
    assert scanned_obj["status"] in ("Suspicious", "Malicious", "Unable to Verify")

    # 3. Delete cleanly
    del_res = requests.delete(f"{API_BASE_URL}/api/incoming-links/{inc_id}", headers=headers, timeout=10)
    assert del_res.status_code == 200


@pytest.mark.gradle
def test_android_gradle_unit_test_suite():
    if os.name == "nt":
        cmd = [str(REPO_ROOT / "gradlew.bat"), "testDebugUnitTest", "--no-daemon"]
    else:
        cmd = ["./gradlew", "testDebugUnitTest", "--no-daemon"]

    proc = subprocess.run(cmd, cwd=str(REPO_ROOT), capture_output=True, text=True, timeout=240)
    assert proc.returncode == 0, f"Gradle testDebugUnitTest failed:\n{proc.stdout}\n{proc.stderr}"

    results_dir = REPO_ROOT / "app" / "build" / "test-results" / "testDebugUnitTest"
    xml_files = list(results_dir.glob("TEST-*.xml"))
    assert len(xml_files) >= 5, "Expected at least 5 Kotlin unit test suites in test-results"
    failures = 0
    total_tests = 0
    for xf in xml_files:
        root = ET.parse(xf).getroot()
        total_tests += int(root.attrib.get("tests", 0))
        failures += int(root.attrib.get("failures", 0)) + int(root.attrib.get("errors", 0))
    assert total_tests > 0 and failures == 0, f"Gradle unit failures={failures}/{total_tests}"
