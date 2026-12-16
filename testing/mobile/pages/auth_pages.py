"""Android Authentication & OTP Password Recovery Page Objects."""

from .base_page import BaseAndroidPage


class LoginPage(BaseAndroidPage):
    def enter_credentials(self, email: str, password: str) -> None:
        self.type_into_field_by_hint_or_index(email, 0)
        self.type_into_field_by_hint_or_index(password, 1)
        self.hide_keyboard_safe()

    def tap_sign_in(self) -> None:
        self.click_text("Sign In")

    def tap_forgot_password(self) -> None:
        self.click_text("Forgot Password")

    def tap_create_account(self) -> None:
        self.click_text("Create Account")


class SignUpPage(BaseAndroidPage):
    def register(self, full_name: str, email: str, password: str, confirm_password: str) -> None:
        self.type_into_field_by_hint_or_index(full_name, 0)
        self.type_into_field_by_hint_or_index(email, 1)
        self.type_into_field_by_hint_or_index(password, 2)
        self.type_into_field_by_hint_or_index(confirm_password, 3)
        self.hide_keyboard_safe()
        self.click_text("Create Account")


class ForgotPasswordPage(BaseAndroidPage):
    def request_otp(self, email: str) -> None:
        self.type_into_field_by_hint_or_index(email, 0)
        self.hide_keyboard_safe()
        self.click_text("Send")


class OtpVerificationPage(BaseAndroidPage):
    def enter_otp(self, code: str) -> None:
        for idx, digit in enumerate(code[:6]):
            self.type_into_field_by_hint_or_index(digit, idx)
        self.hide_keyboard_safe()
        self.click_text("Verify OTP")

    def tap_resend(self) -> None:
        self.click_text("Resend")


class ResetPasswordPage(BaseAndroidPage):
    def set_new_password(self, new_pw: str, confirm_pw: str) -> None:
        self.type_into_field_by_hint_or_index(new_pw, 0)
        self.type_into_field_by_hint_or_index(confirm_pw, 1)
        self.hide_keyboard_safe()
        self.click_text("Update Password")
