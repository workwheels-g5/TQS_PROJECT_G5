"""Merge JUnit XML reports into one <testsuites> file (Xray creates one Test Execution per import)."""
import sys
import xml.etree.ElementTree as ET

out_path, *inputs = sys.argv[1:]
merged = ET.Element("testsuites")
for path in inputs:
    root = ET.parse(path).getroot()
    suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
    merged.extend(suites)
ET.ElementTree(merged).write(out_path, encoding="utf-8", xml_declaration=True)
print(f"{len(merged)} test suites from {len(inputs)} files -> {out_path}")
