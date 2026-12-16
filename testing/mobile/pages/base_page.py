"""Base Page Object utilities for Android UiAutomator2 / Jetpack Compose automation."""

from __future__ import annotations

from typing import Optional
from appium.webdriver.common.appiumby import AppiumBy
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC


class BaseAndroidPage:
    def __init__(self, driver, timeout: int = 15) -> None:
        self.driver = driver
        self.timeout = timeout

    def wait_for_text(self, text: str, exact: bool = False, timeout: Optional[int] = None):
        wait = WebDriverWait(self.driver, timeout or self.timeout)
        pred = f'@text="{text}"' if exact else f'contains(@text, "{text}")'
        desc_pred = f'@content-desc="{text}"' if exact else f'contains(@content-desc, "{text}")'
        locator = (AppiumBy.XPATH, f'//*[{pred} or {desc_pred}]')
        return wait.until(EC.presence_of_element_located(locator))

    def click_text(self, text: str, exact: bool = False) -> None:
        el = self.wait_for_text(text, exact=exact)
        el.click()

    def type_into_field_by_hint_or_index(self, value: str, field_index: int = 0) -> None:
        wait = WebDriverWait(self.driver, self.timeout)
        inputs = wait.until(
            EC.presence_of_all_elements_located((AppiumBy.CLASS_NAME, "android.widget.EditText"))
        )
        target = inputs[field_index]
        target.click()
        target.clear()
        target.send_keys(value)

    def has_text(self, text: str, timeout: int = 5) -> bool:
        try:
            self.wait_for_text(text, exact=False, timeout=timeout)
            return True
        except Exception:
            return False

    def hide_keyboard_safe(self) -> None:
        try:
            self.driver.hide_keyboard()
        except Exception:
            pass
