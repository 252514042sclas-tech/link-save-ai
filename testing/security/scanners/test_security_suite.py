"""Pytest wrapper for discoverable security suite tests."""

from __future__ import annotations

import pytest

from security.scanners.api_security_audit import run_dynamic_api_security_checks
from security.scanners.static_security_audit import run_static_security_checks


@pytest.mark.security
def test_static_security_sast_and_secrets():
    results = run_static_security_checks()
    failures = [r for r in results if r.status == "Failed"]
    assert not failures, f"Static security failures: {[(f.test_id, f.error_message) for f in failures]}"


@pytest.mark.security
def test_dynamic_api_security_posture():
    results, _ = run_dynamic_api_security_checks()
    if any(r.status == "Blocked" and r.test_id == "SEC-DYN-00" for r in results):
        pytest.skip("Localhost PHP API unavailable for dynamic security tests")
    failures = [r for r in results if r.status == "Failed"]
    assert not failures, f"Dynamic security failures: {[(f.test_id, f.error_message) for f in failures]}"
