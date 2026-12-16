"""Base Page Object utilities for Android UiAutomator2 / Jetpack Compose automation."""

from __future__ import annotations

import time
from typing import Optional
from appium.webdriver.common.appiumby import AppiumBy
from selenium.common.exceptions import StaleElementReferenceException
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
        try:
            el = self.wait_for_text(text, exact=exact, timeout=self.timeout)
            el.click()
            return
        except Exception:
            pass

        # Vertical swipe down safely using W3C pointer gesture without triggering HorizontalPager sideways scroll
        size = self.driver.get_window_size()
        w, h = size["width"], size["height"]
        for _ in range(7):
            self.driver.execute_script(
                "mobile: swipeGesture",
                {
                    "left": int(w * 0.2),
                    "top": int(h * 0.25),
                    "width": int(w * 0.6),
                    "height": int(h * 0.5),
                    "direction": "up",
                    "percent": 0.75,
                },
            )
            if self.has_text(text, timeout=2):
                el = self.wait_for_text(text, exact=exact, timeout=4)
                el.click()
                return
        raise AssertionError(f"Element with text '{text}' not found after scrolling")

    def type_into_field_by_hint_or_index(self, value: str, field_index: int = 0) -> None:
        wait = WebDriverWait(self.driver, self.timeout)
        last_err: Optional[Exception] = None
        for _ in range(4):
            try:
                inputs = wait.until(
                    EC.presence_of_all_elements_located((AppiumBy.CLASS_NAME, "android.widget.EditText"))
                )
                inputs[field_index].click()
                time.sleep(0.2)
                inputs = wait.until(
                    EC.presence_of_all_elements_located((AppiumBy.CLASS_NAME, "android.widget.EditText"))
                )
                inputs[field_index].send_keys(value)
                return
            except (StaleElementReferenceException, IndexError) as exc:
                last_err = exc
                time.sleep(0.25)
        if last_err is not None:
            raise last_err

    def has_text(self, text: str, timeout: int = 5) -> bool:
        try:
            self.wait_for_text(text, exact=False, timeout=timeout)
            return True
        except Exception:
            return False

    def hide_keyboard_safe(self) -> None:
        # Compose layouts use imePadding(); avoid Appium hide_keyboard() sending KEYCODE_BACK.
        return None
