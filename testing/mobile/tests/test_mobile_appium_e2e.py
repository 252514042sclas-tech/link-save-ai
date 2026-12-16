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
    if login.has_text("Sign In", timeout=5):
        if login.has_text("Welcome Back", timeout=2) or login.has_text("Forgot Password", timeout=3):
            pass
        else:
            login.tap_sign_in()
        login.enter_credentials(ephemeral_mobile_user["email"], ephemeral_mobile_user["password"])
        login.tap_sign_in()

    home = HomeDashboardPage(appium_driver)
    assert home.is_loaded(), "Expected HomeDashboardScreen after sign in"

    home.navigate_tab("Scanner")
    scanner = ScannerPage(appium_driver)
    scanner.enter_input("http://paypal-security-verify.xyz/login")
    scanner.tap_scan()

    result = ScanResultPage(appium_driver)
    assert result.wait_for_verdict("Suspicious", timeout=30)

    home.navigate_tab("History")
    history = ScanHistoryPage(appium_driver)
    assert history.has_text("paypal-security-verify.xyz", timeout=10)


@pytest.mark.appium
def test_appium_incoming_links_and_settings_navigation(appium_driver):
    home = HomeDashboardPage(appium_driver)
    home.open_incoming_links()
    incoming = IncomingLinksPage(appium_driver)
    assert incoming.has_text("Incoming Links", timeout=8)
    incoming.select_filter("Pending")

    home.navigate_tab("Settings")
    settings = SettingsPage(appium_driver)
    assert settings.has_text("Notification", timeout=8)


@pytest.mark.appium
def test_appium_forgot_password_otp_flow_navigation(appium_driver, ephemeral_mobile_user):
    login = LoginPage(appium_driver)
    if login.has_text("Forgot Password", timeout=4):
        login.tap_forgot_password()
        fp = ForgotPasswordPage(appium_driver)
        fp.request_otp(ephemeral_mobile_user["email"])
        assert fp.has_text("Enter 6-Digit", timeout=10) or fp.has_text("OTP", timeout=10)
