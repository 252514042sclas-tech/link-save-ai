"""Pytest configuration and shared fixtures for Mobile testing."""

from __future__ import annotations

import json
import os
import secrets
import shutil
import subprocess
import time
from pathlib import Path
from typing import Dict, Generator, Optional

import pytest
import requests

REPO_ROOT = Path(__file__).resolve().parents[3]
TESTING_ROOT = REPO_ROOT / "testing"
TEST_DATA_DIR = TESTING_ROOT / "test-data"
CAPS_PATH = TESTING_ROOT / "mobile" / "config" / "appium_caps.json"

API_BASE_URL = os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api").rstrip("/")
ML_BASE_URL = os.getenv("LINKSAFE_ML_BASE_URL", "http://127.0.0.1:8000").rstrip("/")
APPIUM_URL = os.getenv("APPIUM_SERVER_URL", "http://127.0.0.1:4723").rstrip("/")


def is_api_reachable() -> bool:
    try:
        r = requests.get(f"{API_BASE_URL}/api/faqs", timeout=4)
        return r.status_code == 200
    except Exception:
        return False


def is_appium_and_device_ready() -> bool:
    adb = shutil.which("adb") or str(Path(os.getenv("LOCALAPPDATA", "")) / "Android/Sdk/platform-tools/adb.exe")
    if not Path(adb).exists() and not shutil.which("adb"):
        return False
    try:
        out = subprocess.check_output([adb, "devices"], text=True, timeout=5)
        attached = [ln for ln in out.splitlines()[1:] if "\tdevice" in ln]
        if not attached:
            return False
        resp = requests.get(f"{APPIUM_URL}/status", timeout=3)
        return resp.status_code == 200
    except Exception:
        return False


@pytest.fixture(scope="session")
def test_urls_data() -> Dict:
    return json.loads((TEST_DATA_DIR / "test_urls.json").read_text(encoding="utf-8"))


@pytest.fixture(scope="session")
def test_messages_data() -> Dict:
    return json.loads((TEST_DATA_DIR / "test_messages.json").read_text(encoding="utf-8"))


@pytest.fixture(scope="module")
def ephemeral_mobile_user() -> Generator[Dict[str, str], None, None]:
    if not is_api_reachable():
        pytest.skip(f"LinkSafe PHP API not reachable at {API_BASE_URL}")

    suffix = f"{int(time.time())}_{secrets.token_hex(4)}"
    email = os.getenv("LINKSAFE_TEST_EMAIL") or f"qa_mob_{suffix}@example.org"
    password = os.getenv("LINKSAFE_TEST_PASSWORD") or f"QaPass#{secrets.token_hex(4)}9A"

    headers_created = False
    token = ""
    user_id = ""
    if not os.getenv("LINKSAFE_TEST_EMAIL"):
        resp = requests.post(
            f"{API_BASE_URL}/api/auth/register",
            json={"name": f"QA Mobile {suffix}", "email": email, "password": password},
            timeout=10,
        )
        assert resp.status_code == 201, f"Ephemeral user registration failed: {resp.text}"
        data = resp.json()["data"]
        token = data["token"]
        user_id = str(data["user"]["id"])
        headers_created = True
    else:
        resp = requests.post(
            f"{API_BASE_URL}/api/auth/login",
            json={"email": email, "password": password},
            timeout=10,
        )
        assert resp.status_code == 200, f"Configured test login failed: {resp.status_code}"
        data = resp.json()["data"]
        token = data["token"]
        user_id = str(data["user"]["id"])

    user_ctx = {"email": email, "password": password, "token": token, "user_id": user_id}
    yield user_ctx

    auth_hdr = {"Authorization": f"Bearer {token}"}
    try:
        if headers_created:
            requests.delete(f"{API_BASE_URL}/api/scans", headers=auth_hdr, timeout=5)
            requests.delete(f"{API_BASE_URL}/api/notifications", headers=auth_hdr, timeout=5)
            inc = requests.get(f"{API_BASE_URL}/api/incoming-links", headers=auth_hdr, timeout=5)
            if inc.status_code == 200:
                items = inc.json().get("data", {}).get("items", []) or inc.json().get("data", [])
                if isinstance(items, list):
                    for item in items:
                        iid = item.get("id")
                        if iid:
                            requests.delete(f"{API_BASE_URL}/api/incoming-links/{iid}", headers=auth_hdr, timeout=5)
        requests.post(f"{API_BASE_URL}/api/auth/logout", headers=auth_hdr, timeout=5)
    except Exception:
        pass


@pytest.fixture(scope="module")
def appium_driver() -> Generator[Optional[object], None, None]:
    if not is_appium_and_device_ready():
        pytest.skip("Appium server (:4723) or connected Android device/emulator not available")

    from appium import webdriver
    from appium.options.android import UiAutomator2Options

    caps = json.loads(CAPS_PATH.read_text(encoding="utf-8"))
    caps.setdefault("appium:adbExecTimeout", 60000)
    default_apk = REPO_ROOT / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
    apk_env = os.getenv("ANDROID_APK_PATH") or (str(default_apk) if default_apk.exists() else "")
    if apk_env and Path(apk_env).exists():
        caps["appium:app"] = str(Path(apk_env).resolve())
    else:
        caps["appium:noReset"] = True
    udid = os.getenv("ANDROID_DEVICE_UDID")
    if not udid:
        adb = shutil.which("adb") or str(Path(os.getenv("LOCALAPPDATA", "")) / "Android/Sdk/platform-tools/adb.exe")
        try:
            out = subprocess.check_output([adb, "devices"], text=True, timeout=5)
            attached = [ln.split("\t")[0] for ln in out.splitlines()[1:] if "\tdevice" in ln]
            if attached:
                udid = attached[0]
        except Exception:
            pass
    if udid:
        caps["appium:udid"] = udid

    options = UiAutomator2Options().load_capabilities(caps)
    driver = webdriver.Remote(APPIUM_URL, options=options)
    yield driver
    try:
        driver.quit()
    except Exception:
        pass
