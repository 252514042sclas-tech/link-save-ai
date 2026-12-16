"""Android Universal URL / Message Scanner and Scan Result Page Objects."""

from .base_page import BaseAndroidPage


class ScannerPage(BaseAndroidPage):
    def enter_input(self, value: str) -> None:
        self.type_into_field_by_hint_or_index(value, 0)
        self.hide_keyboard_safe()

    def tap_clear(self) -> None:
        self.click_text("Clear")

    def tap_paste(self) -> None:
        self.click_text("Paste")

    def tap_scan(self) -> None:
        self.click_text("Scan Link")


class ScanResultPage(BaseAndroidPage):
    def wait_for_verdict(self, expected_keyword: str, timeout: int = 25) -> bool:
        return self.has_text(expected_keyword, timeout=timeout)

    def tap_save_link(self) -> None:
        self.click_text("Save")
