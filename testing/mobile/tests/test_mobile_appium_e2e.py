"""
Appium End-to-End Android UI Automation Suite (Page Object Model).
Skipped cleanly if Appium Server (:4723) or an Android emulator/device is unavailable.
"""

from __future__ import annotations

import pytest

from mobile.pages import (
    ForgotPasswordPage,
    HomeDashboardPage,
    IncomingLinksPage,
    LoginPage,
    ScanHistoryPage,
    ScannerPage,
    ScanResultPage,
    SettingsPage,
)


@pytest.mark.appium
def test_appium_login_scan_and_history_e2e(appium_driver, ephemeral_mobile_user):
    login = LoginPage(appium_driver)
    if login.has_text("Sign In", timeout=10) and not login.has_text("Forgot password?", timeout=2):
        login.tap_sign_in()

    if login.has_text("Forgot password?", timeout=6):
        login.enter_credentials(ephemeral_mobile_user["email"], ephemeral_mobile_user["password"])
        login.click_text("Sign In", exact=True)
        login.confirm_login_dialog_if_shown()

    home = HomeDashboardPage(appium_driver)
    assert home.is_loaded(), "Expected HomeDashboardScreen after sign in"

    home.navigate_tab("Scan")
    scanner = ScannerPage(appium_driver)
    scanner.enter_input("http://paypal-security-verify.xyz/login")
    scanner.tap_scan()

    result = ScanResultPage(appium_driver)
    assert result.wait_for_verdict("Suspicious Link Detected", timeout=35)
    appium_driver.back()

    home.navigate_tab("History")
    history = ScanHistoryPage(appium_driver)
    assert history.has_text("paypal-security-verify", timeout=15)


@pytest.mark.appium
def test_appium_incoming_links_and_settings_navigation(appium_driver):
    home = HomeDashboardPage(appium_driver)
    home.navigate_tab("Home")
    home.open_incoming_links()
    incoming = IncomingLinksPage(appium_driver)
    assert incoming.has_text("Incoming Links", timeout=10)
    incoming.select_filter("Pending")
    appium_driver.back()

    home.navigate_tab("Settings")
    settings = SettingsPage(appium_driver)
    assert settings.has_text("Notification", timeout=10) or settings.has_text("Sign Out", timeout=10)


@pytest.mark.appium
def test_appium_forgot_password_otp_flow_navigation(appium_driver, ephemeral_mobile_user):
    settings = SettingsPage(appium_driver)
    if not settings.has_text("Forgot password?", timeout=2):
        settings.tap_logout()

    login = LoginPage(appium_driver)
    if login.has_text("Sign In", timeout=6) and not login.has_text("Forgot password?", timeout=2):
        login.tap_sign_in()

    assert login.has_text("Forgot password?", timeout=10)
    login.tap_forgot_password()

    fp = ForgotPasswordPage(appium_driver)
    assert fp.has_text("Forgot Password", timeout=8)
    fp.request_otp(ephemeral_mobile_user["email"])
    assert fp.has_text("Enter 6-Digit", timeout=25) or fp.has_text("Verify OTP", timeout=25)
