"""Android Scan History, Saved Links, and Security Alerts Page Objects."""

from .base_page import BaseAndroidPage


class ScanHistoryPage(BaseAndroidPage):
    def select_filter(self, filter_label: str) -> None:
        self.click_text(filter_label, exact=True)

    def search(self, query: str) -> None:
        self.type_into_field_by_hint_or_index(query, 0)
        self.hide_keyboard_safe()


class SavedLinksPage(BaseAndroidPage):
    def contains_domain(self, domain: str) -> bool:
        return self.has_text(domain, timeout=8)


class SecurityAlertsPage(BaseAndroidPage):
    def tap_mark_all_read(self) -> None:
        self.click_text("Mark All")
