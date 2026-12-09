"""Fail CI if required JVM tests did not actually execute."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

root = Path(sys.argv[1])
reports = sorted(root.glob("TEST-*.xml"))
if not reports:
    sys.exit("No JUnit XML reports")
tests = failures = errors = skipped = 0
for report in reports:
    suite = ET.parse(report).getroot()
    tests += int(suite.attrib.get("tests", 0))
    failures += int(suite.attrib.get("failures", 0))
    errors += int(suite.attrib.get("errors", 0))
    skipped += int(suite.attrib.get("skipped", 0))
print(f"JUnit: tests={tests} failures={failures} errors={errors} skipped={skipped}")
minimum = int(sys.argv[2]) if len(sys.argv) > 2 else 7
if tests < minimum or failures or errors or skipped:
    sys.exit("Required JVM test gate failed")
