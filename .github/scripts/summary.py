"""Writes a Markdown summary of unit tests, coverage and lint for the GitHub Actions job page."""
import glob
import re
import xml.etree.ElementTree as ET

lines = ["## Sailwise CI", ""]

tests = failures = skipped = 0
for path in glob.glob("app/build/test-results/testDebugUnitTest/*.xml"):
    suite = ET.parse(path).getroot()
    tests += int(suite.get("tests", 0))
    failures += int(suite.get("failures", 0)) + int(suite.get("errors", 0))
    skipped += int(suite.get("skipped", 0))
status = "✅" if failures == 0 and tests > 0 else "❌"
lines.append(f"| Check | Result |")
lines.append(f"|---|---|")
lines.append(f"| Unit tests | {status} {tests - failures - skipped} passed, {failures} failed, {skipped} skipped |")

try:
    report = ET.parse("app/build/reports/kover/reportDebug.xml").getroot()
    counters = {c.get("type"): c for c in report.findall("counter")}

    def percent(kind):
        c = counters[kind]
        covered, missed = int(c.get("covered")), int(c.get("missed"))
        return 100 * covered / (covered + missed)

    line_cov = percent("LINE")
    mark = "✅" if line_cov >= 85 else "❌"
    lines.append(f"| Coverage (min 85% lines) | {mark} {line_cov:.1f}% lines, {percent('BRANCH'):.1f}% branches |")
except (FileNotFoundError, KeyError, ET.ParseError):
    lines.append("| Coverage | ⚠️ no report |")

try:
    lint = open("app/build/reports/lint-results-debug.xml", encoding="utf-8").read()
    issues = len(re.findall(r"<issue\s", lint))
    lines.append(f"| Lint | {'✅' if issues == 0 else '⚠️'} {issues} issue(s) |")
except FileNotFoundError:
    lines.append("| Lint | ⚠️ not run |")

print("\n".join(lines))
