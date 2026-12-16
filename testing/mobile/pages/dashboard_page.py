"""Android Home Dashboard & Bottom Navigation Page Object."""

from .base_page import BaseAndroidPage


class HomeDashboardPage(BaseAndroidPage):
    def is_loaded(self) -> bool:
        return self.has_text("Incoming", timeout=12) or self.has_text("Security", timeout=12)

    def navigate_tab(self, tab_label: str) -> None:
        target = "Scan" if tab_label == "Scanner" else tab_label
        self.click_text(target, exact=True)

    def open_incoming_links(self) -> None:
        self.click_text("Incoming")

    def open_threat_radar(self) -> None:
        self.click_text("Threat Radar")

    def open_report_phishing(self) -> None:
        self.click_text("Report")
