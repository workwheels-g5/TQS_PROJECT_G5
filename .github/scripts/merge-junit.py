"""Merge JUnit XML reports into one <testsuites> file (Xray creates one Test Execution per import).

With --cucumber, each Cucumber scenario in the reports gets the stories of its @SCRUM-n tags as the
"requirements" property, so Xray links the Test to the story (requirement coverage, PM5). The scenarios
reach Xray through the JUnit report of AcceptanceIT, whose test cases are named after the scenarios.

Usage: merge-junit.py [--cucumber cucumber.json] out.xml TEST-*.xml...
"""
import json
import re
import sys
import xml.etree.ElementTree as ET

STORY_TAG = re.compile(r"^@(SCRUM-\d+)$")


def stories_by_scenario(cucumber_path):
    """Scenario name -> story keys from its own and its feature's tags (sorted, no duplicates)."""
    with open(cucumber_path, encoding="utf-8") as f:
        features = json.load(f)
    stories = {}
    for feature in features:
        feature_tags = [t["name"] for t in feature.get("tags", [])]
        for element in feature.get("elements", []):
            if element.get("type") != "scenario":
                continue
            tags = feature_tags + [t["name"] for t in element.get("tags", [])]
            keys = {m.group(1) for m in map(STORY_TAG.match, tags) if m}
            stories.setdefault(element["name"], set()).update(keys)
    return stories


def add_requirements(suites, stories):
    """Adds <properties><property name="requirements" .../></properties> to the matching test cases."""
    linked = 0
    for suite in suites:
        for case in suite.iter("testcase"):
            keys = stories.get(case.get("name"))
            if not keys:
                continue
            properties = case.find("properties")
            if properties is None:
                properties = ET.Element("properties")
                case.insert(0, properties)
            ET.SubElement(properties, "property", name="requirements", value=",".join(sorted(keys)))
            linked += 1
    return linked


def main(argv):
    cucumber = None
    if argv[:1] == ["--cucumber"]:
        cucumber, argv = argv[1], argv[2:]
    out_path, *inputs = argv
    merged = ET.Element("testsuites")
    for path in inputs:
        root = ET.parse(path).getroot()
        merged.extend([root] if root.tag == "testsuite" else root.findall("testsuite"))
    linked = add_requirements(merged, stories_by_scenario(cucumber)) if cucumber else 0
    ET.ElementTree(merged).write(out_path, encoding="utf-8", xml_declaration=True)
    print(f"{len(merged)} test suites from {len(inputs)} files -> {out_path}; {linked} scenarios linked to stories")


if __name__ == "__main__":
    main(sys.argv[1:])
