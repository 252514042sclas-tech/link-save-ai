"""Strict validation check for the existing 1,200-case Excel workbook."""

from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_test_suite_workbook import OUTPUT_XLSX, validate_workbook_file  # noqa: E402


def test_complete_1200_excel_workbook_schema():
    stats = validate_workbook_file(OUTPUT_XLSX)
    total = sum(sum(c.values()) for c in stats.values())
    assert total == 1200, f"Expected 1200 total cases, got {total}"
