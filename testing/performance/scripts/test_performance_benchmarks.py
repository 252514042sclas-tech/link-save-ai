"""Pytest wrapper for discoverable performance smoke benchmark."""

from __future__ import annotations

import pytest

from performance.scripts.run_performance_suite import execute_performance_benchmarks


@pytest.mark.performance
def test_controlled_performance_benchmarks():
    results = execute_performance_benchmarks()
    failures = [r for r in results if r.status == "Failed"]
    assert not failures, f"Performance SLA failures: {[(f.test_id, f.details) for f in failures]}"
