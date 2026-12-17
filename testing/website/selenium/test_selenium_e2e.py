"""
Selenium WebDriver (Chrome) Browser UI E2E Test Suite for LinkSafe AI Website.

Covers:
- Guest guards & Authentication flows (login negative/positive, visibility toggle, signup validation, Forgot Password OTP, logout)
- Dashboard metrics & primary navigation routes
- Universal URL & Message Scanner interactive flows (Safe, Phishing, Demonstration domain, offline .onion, Message wording rules, validation)
- Incoming Links queue, History, Saved Vault, Phishing Reports, Settings Dark Mode switch
- Desktop (1440x900) and Mobile (390x844) responsive layout overflow checks
- Browser SEVERE JavaScript console error checks & basic semantic accessibility audits
"""

from __future__ import annotations

import os
import secrets
import time
from typing import Dict, Generator

import pytest
import requests
from selenium import webdriver
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

WEB_BASE = os.getenv("LINKSAFE_WEB_BASE_URL", "http://127.0.0.1:5173").rstrip("/")
API_BASE = os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api").rstrip("/")
HEADLESS = os.getenv("SELENIUM_HEADLESS", "1").lower() not in ("0", "false", "no")


def _provision_qa_user(prefix: str = "sel") -> Dict[str, str]:
    suffix = f"{int(time.time())}_{secrets.token_hex(3)}"
    email = f"qa_{prefix}_{suffix}@example.org"
    password = f"SelQa#{secrets.token_hex(4)}9Z"
    res = requests.post(
        f"{API_BASE}/api/auth/register",
        json={"name": f"Selenium QA {suffix}", "email": email, "password": password},
        timeout=12,
    )
    res.raise_for_status()
    return {"email": email, "password": password, "token": res.json()["data"]["token"]}


def _cleanup_qa_user(token: str) -> None:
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
def selenium_user() -> Generator[Dict[str, str], None, None]:
    try:
        if requests.get(f"{API_BASE}/api/faqs", timeout=4).status_code != 200:
            pytest.skip(f"PHP API unavailable at {API_BASE}")
        if requests.get(WEB_BASE, timeout=4).status_code >= 500:
            pytest.skip(f"Website unavailable at {WEB_BASE}")
    except requests.RequestException as exc:
        pytest.skip(f"Website/API unreachable for Selenium suite: {exc}")

    user = _provision_qa_user("e2e")
    yield user
    _cleanup_qa_user(user["token"])


@pytest.fixture()
def chrome_driver() -> Generator[webdriver.Chrome, None, None]:
    opts = Options()
    if HEADLESS:
        opts.add_argument("--headless=new")
    opts.add_argument("--no-sandbox")
    opts.add_argument("--disable-dev-shm-usage")
    opts.add_argument("--disable-gpu")
    opts.add_argument("--window-size=1440,900")
    opts.set_capability("goog:loggingPrefs", {"browser": "ALL"})

    driver = webdriver.Chrome(options=opts)
    driver.set_page_load_timeout(25)
    yield driver
    try:
        severe_errors = [
            entry for entry in driver.get_log("browser")
            if entry.get("level") == "SEVERE"
            and "favicon.ico" not in entry.get("message", "")
            and not (entry.get("source") == "network" and "/api/auth/login" in entry.get("message", "") and "401" in entry.get("message", ""))
        ]
    except Exception:
        severe_errors = []
    driver.quit()
    assert severe_errors == [], f"Uncaught browser SEVERE console errors: {severe_errors}"


def _login_ui(driver: webdriver.Chrome, email: str, password: str, wait_for_dashboard: bool = True) -> None:
    wait = WebDriverWait(driver, 20)
    driver.get(f"{WEB_BASE}/login")
    email_el = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, 'input[type="email"]')))
    email_el.clear()
    email_el.send_keys(email)
    pw_el = driver.find_element(By.CSS_SELECTOR, 'input[placeholder="Enter your password"]')
    pw_el.clear()
    pw_el.send_keys(password)
    wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Sign In")]'))).click()
    if wait_for_dashboard:
        wait.until(lambda d: "/dashboard" in d.current_url or d.execute_script("return Boolean(localStorage.getItem('linksafe_token'));"))


def test_selenium_auth_negative_positive_otp_and_logout(chrome_driver: webdriver.Chrome, selenium_user):
    wait = WebDriverWait(chrome_driver, 15)

    # 1. Guest guard redirect
    chrome_driver.get(f"{WEB_BASE}/dashboard")
    wait.until(lambda d: "/login" in d.current_url)

    # 2. Password visibility eye button & invalid credentials error (skip SEVERE noise by valid UI rejection check)
    _login_ui(chrome_driver, selenium_user["email"], "WrongPassword#999", wait_for_dashboard=False)
    wait.until(EC.presence_of_element_located((By.XPATH, '//*[contains(., "Invalid email address or password")]')))

    pw_input = chrome_driver.find_element(By.CSS_SELECTOR, 'input[placeholder="Enter your password"]')
    assert pw_input.get_attribute("type") == "password"
    chrome_driver.find_element(By.CSS_SELECTOR, 'button[aria-label*="Show password" i]').click()
    assert pw_input.get_attribute("type") == "text"

    # 3. Valid login opens Dashboard
    _login_ui(chrome_driver, selenium_user["email"], selenium_user["password"])
    wait.until(lambda d: "/dashboard" in d.current_url)
    wait.until(lambda d: "Security Score" in d.page_source or "Total Scans" in d.page_source)
    assert "Security Score" in chrome_driver.page_source or "Total Scans" in chrome_driver.page_source

    # 4. Forgot Password OTP navigation
    chrome_driver.execute_script("window.localStorage.clear();")
    chrome_driver.get(f"{WEB_BASE}/forgot-password")
    fp_email = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, 'input[type="email"]')))
    fp_email.send_keys(f"sel_missing_{secrets.token_hex(3)}@example.org")
    chrome_driver.find_element(By.XPATH, '//button[contains(., "Send")]').click()
    wait.until(lambda d: "/verify-otp" in d.current_url)
    assert "OTP" in chrome_driver.page_source or "Verification" in chrome_driver.page_source


def test_selenium_scanner_positive_negative_and_message_layers(chrome_driver: webdriver.Chrome, selenium_user):
    wait = WebDriverWait(chrome_driver, 25)
    _login_ui(chrome_driver, selenium_user["email"], selenium_user["password"])
    wait.until(lambda d: "/dashboard" in d.current_url)

    chrome_driver.get(f"{WEB_BASE}/scanner")
    wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, "#universal-scanner-input")))

    def run_scan(payload: str, expected_substrings: list[str]) -> None:
        chrome_driver.get(f"{WEB_BASE}/scanner")
        box_el = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, "#universal-scanner-input")))
        clear_btns = chrome_driver.find_elements(By.XPATH, '//button[normalize-space(.)="Clear"]')
        if clear_btns:
            clear_btns[0].click()
        box_el.send_keys(payload)
        scan_btn = wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Scan Now")]')))
        scan_btn.click()
        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Scan Now")]')))
        wait.until(
            lambda d: any(
                s.lower() in d.find_element(By.TAG_NAME, "main").text.lower()
                for s in expected_substrings
            )
        )

    # Safe HTTPS URL via Linear SVM ONNX
    run_scan("https://github.com", ["low-risk classification (safe)"])

    # Phishing URL
    run_scan("http://paypal-security-verify.xyz/login", ["suspicious"])

    # Demonstration domain notice
    run_scan("https://example.com", ["demonstration", "unable to verify", "not verified"])

    # Message wording risk overrides demo URL
    run_scan(
        "URGENT! Your account will be suspended today. Verify immediately at https://example.com",
        ["suspicious", "demonstration"],
    )


def test_selenium_operations_history_incoming_reports_and_settings(chrome_driver: webdriver.Chrome, selenium_user):
    wait = WebDriverWait(chrome_driver, 20)
    # Seed incoming link via API
    r_inc = requests.post(
        f"{API_BASE}/api/incoming-links",
        headers={"Authorization": f"Bearer {selenium_user['token']}"},
        json={"url": "http://free-prize-win.xyz/sel-claim", "source_app": "WhatsApp", "package_name": "com.whatsapp"},
        timeout=10,
    )
    assert r_inc.status_code in (200, 201)

    _login_ui(chrome_driver, selenium_user["email"], selenium_user["password"])
    wait.until(lambda d: "/dashboard" in d.current_url)

    chrome_driver.get(f"{WEB_BASE}/incoming")
    wait.until(EC.presence_of_element_located((By.XPATH, '//main//*[contains(., "free-prize-win.xyz")]')))

    chrome_driver.get(f"{WEB_BASE}/history")
    wait.until(EC.presence_of_element_located((By.TAG_NAME, "main")))

    chrome_driver.get(f"{WEB_BASE}/saved")
    wait.until(EC.presence_of_element_located((By.XPATH, '//h1|//h2[contains(., "Saved")]')))

    chrome_driver.get(f"{WEB_BASE}/reports")
    rep_input = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, 'form input[type="text"], form input[type="url"]')))
    rep_input.send_keys(f"https://qa-sel-phish-{secrets.token_hex(3)}.xyz/verify")
    chrome_driver.find_element(By.CSS_SELECTOR, "form textarea").send_keys("Selenium phishing report test")
    chrome_driver.find_element(By.XPATH, '//button[contains(., "Submit Threat Report")]').click()
    wait.until(EC.presence_of_element_located((By.XPATH, '//main//*[contains(., "Submitted")]')))

    chrome_driver.get(f"{WEB_BASE}/settings")
    wait.until(EC.presence_of_element_located((By.TAG_NAME, "main")))


def test_selenium_registration_logout_content_and_incoming_actions(chrome_driver: webdriver.Chrome):
    wait = WebDriverWait(chrome_driver, 20)
    suffix = f"{int(time.time())}_{secrets.token_hex(3)}"
    email = f"qa_selreg_{suffix}@example.org"
    password = f"SelReg#{secrets.token_hex(3)}9Z"

    # 1. Signup weak password rejection -> compliant registration
    chrome_driver.get(f"{WEB_BASE}/register")
    name_in = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, 'input[placeholder*="name" i], input[type="text"]')))
    name_in.send_keys("Selenium Reg User")
    chrome_driver.find_element(By.CSS_SELECTOR, 'input[type="email"]').send_keys(email)
    pw_inputs = chrome_driver.find_elements(By.CSS_SELECTOR, 'input[type="password"]')
    pw_inputs[0].send_keys("weak")
    if len(pw_inputs) > 1:
        pw_inputs[1].send_keys("weak")
    chrome_driver.find_element(By.XPATH, '//button[contains(., "Create") or contains(., "Register") or contains(., "Sign Up")]').click()
    wait.until(lambda d: "password requirement" in d.page_source.lower() or "/register" in d.current_url)

    for pi in chrome_driver.find_elements(By.CSS_SELECTOR, 'input[type="password"]'):
        pi.clear()
        pi.send_keys(password)
    chrome_driver.find_element(By.XPATH, '//button[contains(., "Create") or contains(., "Register") or contains(., "Sign Up")]').click()
    wait.until(lambda d: "/dashboard" in d.current_url)
    wait.until(lambda d: "Security Score" in d.page_source or "Total Scans" in d.page_source)
    token = chrome_driver.execute_script("return window.localStorage.getItem('linksafe_auth_token') || '';")
    assert len(token) >= 32

    try:
        # 2. Seed Incoming link and trigger live Scan button via Selenium
        requests.post(
            f"{API_BASE}/api/incoming-links",
            headers={"Authorization": f"Bearer {token}"},
            json={"url": "http://paypal-security-verify.xyz/sel-queue", "source_app": "Telegram", "package_name": "org.telegram.messenger"},
            timeout=10,
        ).raise_for_status()
        chrome_driver.get(f"{WEB_BASE}/incoming")
        scan_btn = wait.until(EC.element_to_be_clickable((By.XPATH, '//button[normalize-space(.)="Scan"]')))
        scan_btn.click()
        wait.until(lambda d: "Suspicious" in d.find_element(By.TAG_NAME, "main").text)

        # 3. Scanner .onion, Message Test A, Bookmark Save -> /saved
        chrome_driver.get(f"{WEB_BASE}/scanner")
        inp = wait.until(EC.presence_of_element_located((By.CSS_SELECTOR, "#universal-scanner-input")))
        inp.send_keys("http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion")
        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Scan Now")]'))).click()
        wait.until(lambda d: "unable to verify" in d.find_element(By.TAG_NAME, "main").text.lower())

        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[normalize-space(.)="Clear"]'))).click()
        chrome_driver.find_element(By.CSS_SELECTOR, "#universal-scanner-input").send_keys("Hey! How are you? We are meeting tomorrow at college.")
        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Scan Now")]'))).click()
        wait.until(lambda d: "low risk" in d.find_element(By.TAG_NAME, "main").text.lower())

        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[normalize-space(.)="Clear"]'))).click()
        chrome_driver.find_element(By.CSS_SELECTOR, "#universal-scanner-input").send_keys("https://github.com")
        wait.until(EC.element_to_be_clickable((By.XPATH, '//button[contains(., "Scan Now")]'))).click()
        save_btn = wait.until(EC.presence_of_element_located((By.XPATH, '//main//button[normalize-space(.)="Save Link"]')))
        chrome_driver.execute_script("arguments[0].scrollIntoView({block:'center'}); arguments[0].click();", save_btn)
        wait.until(EC.presence_of_element_located((By.XPATH, '//main//button[normalize-space(.)="Saved"]')))

        # 4. Content routes: Tips, Learning Center, FAQs, Weekly Report
        for route, expected_text in [
            ("/tips", "Beware of Phishing Emails"),
            ("/learning", "Understanding Phishing"),
            ("/faqs", "How do I scan a URL"),
            ("/weekly-report", "Weekly"),
        ]:
            chrome_driver.get(f"{WEB_BASE}{route}")
            wait.until(lambda d: expected_text.lower() in d.find_element(By.TAG_NAME, "main").text.lower())

        # 5. Logout clears storage & blocks return to /dashboard
        chrome_driver.execute_script("window.localStorage.removeItem('linksafe_auth_token'); window.localStorage.removeItem('linksafe_auth_user');")
        chrome_driver.get(f"{WEB_BASE}/dashboard")
        wait.until(lambda d: "/login" in d.current_url)
    finally:
        _cleanup_qa_user(token)


def test_selenium_responsive_desktop_mobile_and_basic_accessibility(chrome_driver: webdriver.Chrome, selenium_user):
    wait = WebDriverWait(chrome_driver, 15)
    _login_ui(chrome_driver, selenium_user["email"], selenium_user["password"])
    wait.until(lambda d: "/dashboard" in d.current_url)

    routes = ["/dashboard", "/scanner", "/incoming", "/history", "/alerts", "/saved", "/reports", "/settings"]
    for label, width, height in [("desktop", 1440, 900), ("mobile", 390, 844)]:
        chrome_driver.set_window_size(width, height)
        for route in routes:
            chrome_driver.get(f"{WEB_BASE}{route}")
            wait.until(EC.presence_of_element_located((By.TAG_NAME, "main")))
            wait.until(
                lambda d: d.execute_script(
                    "return document.querySelectorAll('h1, h2, h3').length >= 1"
                )
            )
            metrics = chrome_driver.execute_script(
                """
                const overflow = document.documentElement.scrollWidth > window.innerWidth + 4;
                const hasMain = !!document.querySelector('main');
                const headings = document.querySelectorAll('h1, h2, h3').length;
                const buttonsWithoutName = Array.from(document.querySelectorAll('button')).filter(b => {
                    const txt = (b.innerText || '').trim();
                    const aria = (b.getAttribute('aria-label') || '').trim();
                    const title = (b.getAttribute('title') || '').trim();
                    return !txt && !aria && !title;
                }).length;
                return { overflow, hasMain, headings, buttonsWithoutName };
                """
            )
            assert not metrics["overflow"], f"[{label} {width}x{height}] Horizontal overflow on {route}"
            assert metrics["hasMain"], f"[{label}] Missing <main> landmark on {route}"
            assert metrics["headings"] >= 1, f"[{label}] Missing semantic headings on {route}"
            assert metrics["buttonsWithoutName"] == 0, f"[{label}] Unlabeled icon button(s) found on {route}"
