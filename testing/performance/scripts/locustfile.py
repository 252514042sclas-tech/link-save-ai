"""
Locust Load Testing Profile for LinkSafe AI.
Respects local safety caps; intended for local/staging runs only.
Run headless:
  locust -f testing/performance/scripts/locustfile.py --headless -u 5 -r 1 -t 20s --host http://127.0.0.1
"""

from __future__ import annotations

import os
import secrets
import time
from locust import HttpUser, between, task


class LinkSafeVirtualUser(HttpUser):
    wait_time = between(0.25, 0.75)

    def on_start(self) -> None:
        self.token = ""
        self.api_prefix = os.getenv("LINKSAFE_API_PATH", "/linksafe_api")
        suffix = f"{int(time.time())}_{secrets.token_hex(3)}"
        email = f"qa_locust_{suffix}@example.org"
        pw = f"Locust#{secrets.token_hex(4)}9A"
        with self.client.post(
            f"{self.api_prefix}/api/auth/register",
            json={"name": "Locust VU", "email": email, "password": pw},
            catch_response=True,
            name="POST /api/auth/register",
        ) as resp:
            if resp.status_code == 201:
                self.token = resp.json().get("data", {}).get("token", "")
                resp.success()
            else:
                resp.failure(f"Register status {resp.status_code}")

    def on_stop(self) -> None:
        if self.token:
            hdr = {"Authorization": f"Bearer {self.token}"}
            self.client.delete(f"{self.api_prefix}/api/scans", headers=hdr, name="DELETE /api/scans [cleanup]")
            self.client.post(f"{self.api_prefix}/api/auth/logout", headers=hdr, name="POST /api/auth/logout")

    @task(3)
    def view_dashboard_and_history(self) -> None:
        if not self.token:
            return
        hdr = {"Authorization": f"Bearer {self.token}"}
        self.client.get(f"{self.api_prefix}/api/dashboard", headers=hdr, name="GET /api/dashboard")
        self.client.get(f"{self.api_prefix}/api/scans?limit=50", headers=hdr, name="GET /api/scans")

    @task(2)
    def read_public_knowledge(self) -> None:
        self.client.get(f"{self.api_prefix}/api/faqs", name="GET /api/faqs")
        self.client.get(f"{self.api_prefix}/api/tips", name="GET /api/tips")

    @task(1)
    def scan_url_via_php(self) -> None:
        if not self.token:
            return
        hdr = {"Authorization": f"Bearer {self.token}"}
        self.client.post(
            f"{self.api_prefix}/api/scans",
            json={"url": "http://paypal-security-verify.xyz/login", "source": "Locust QA"},
            headers=hdr,
            name="POST /api/scans",
        )
