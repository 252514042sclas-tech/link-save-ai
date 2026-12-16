"""Android Home Dashboard & Bottom Navigation Page Object."""

from .base_page import BaseAndroidPage


class HomeDashboardPage(BaseAndroidPage):
    def is_loaded(self) -> bool:
        return self.has_text("Security", timeout=10) or self.has_text("Scan", timeout=10)

    def navigate_tab(self, tab_label: str) -> None:
        self.click_text(tab_label)

    def open_incoming_links(self) -> None:
        self.click_text("Incoming")

    def open_threat_radar(self) -> None:
        self.click_text("Threat Radar")

    def open_report_phishing(self) -> None:
        self.click_text("Report")
