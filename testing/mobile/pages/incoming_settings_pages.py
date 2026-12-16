"""Android Incoming Links, Report Phishing, and Settings Page Objects."""

from .base_page import BaseAndroidPage


class IncomingLinksPage(BaseAndroidPage):
    def select_filter(self, status_tab: str) -> None:
        self.click_text(status_tab, exact=True)

    def tap_first_scan(self) -> None:
        self.click_text("Scan")


class SettingsPage(BaseAndroidPage):
    def open_monitoring_setup(self) -> None:
        self.click_text("Notification")

    def tap_logout(self) -> None:
        self.click_text("Sign Out from Device")
        if self.has_text("Log Out", timeout=5):
            self.click_text("Log Out")
        elif self.has_text("Sign Out", timeout=3):
            self.click_text("Sign Out")
        elif self.has_text("Confirm", timeout=3):
            self.click_text("Confirm")


class ReportLinkPage(BaseAndroidPage):
    def submit_report(self, url: str, description: str) -> None:
        self.type_into_field_by_hint_or_index(url, 0)
        self.type_into_field_by_hint_or_index(description, 1)
        self.hide_keyboard_safe()
        self.click_text("Submit")
