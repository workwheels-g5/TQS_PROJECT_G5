"""Merge JUnit XML reports into one <testsuites> file (Xray creates one Test Execution per import).

Every test case that belongs to a story gets the "requirements" property, so Xray links the Test to the
story (requirement coverage, PM5):
- Cucumber scenarios (with --cucumber): the stories of their @SCRUM-n tags. They reach Xray through the
  JUnit report of AcceptanceIT, whose test cases are named after the scenarios.
- JUnit tests: the STORY_RULES below, matched on "TestClass#testMethod". A rule names the class and, when the
  class tests more than one story, the words of the method names that belong to each story.

Usage: merge-junit.py [--cucumber cucumber.json] out.xml TEST-*.xml...
"""
import json
import re
import sys
import xml.etree.ElementTree as ET

STORY_TAG = re.compile(r"^@(SCRUM-\d+)$")

# (pattern on "TestClass#testMethod", stories). A test case gets the stories of every rule it matches.
STORY_RULES = [
    (r"^BackendApplicationIT#", ["SCRUM-19"]),
    (r"^Hub(ApiIT|ControllerTest|ServiceTest)#(returnsTheFiveSeeded|getHubs|listHubs)", ["SCRUM-19"]),
    (r"^Hub(ApiIT|ControllerTest|ServiceTest|Test)#.*(?i:regist|invalidBody|duplicate|code|capacity|update|unknownHub|getHubThat|trims|docked)",
     ["SCRUM-26"]),
    (r"^Hub(ServiceTest|Test)#.*(?i:nearest|coordinates|distance)", ["SCRUM-31"]),
    (r"^Vehicle(ApiIT|ControllerTest|ServiceTest)#.*(?i:regist|duplicate)", ["SCRUM-27"]),
    (r"^Vehicle(ApiIT|ControllerTest|ServiceTest)#.*(?i:listed|listing|listAvailable|emptyList)", ["SCRUM-29"]),
    (r"^VehicleTest#.*(?i:bookable)", ["SCRUM-29"]),
    (r"^VehicleTest#.*(?i:telemetry)", ["SCRUM-34"]),
    (r"^VehicleTest#.*(?i:ride)", ["SCRUM-31"]),
    (r"^(Auth(ApiIT|ControllerTest|ServiceTest)|RegisterRequestValidationTest|TokenServiceTest)#", ["SCRUM-24"]),
    # Fault and ticket tests in the telemetry classes test the automatic ticket (SCRUM-35), not the adapter.
    (r"^(MqttTelemetry(AdapterTest|IT)|TelemetryReadingTest|TelemetryServiceTest)#(?!.*(?i:fault|critical|maintenance|ticket))",
     ["SCRUM-34"]),
    (r"^(FaultEventTest|Maintenance\w*Test)#", ["SCRUM-35"]),
    (r"^(MqttTelemetry(AdapterTest|IT)|TelemetryServiceTest|Trip(ApiIT|ServiceTest))#.*(?i:fault|critical|maintenance|ticket)",
     ["SCRUM-35"]),
    (r"^(Trip\w*|OperatingHoursTest)#", ["SCRUM-31"]),
    (r"^Reservation\w*(Test|IT)#", ["SCRUM-30"]),
    (r"^Ticket(Test|ServiceTest|ControllerTest|ApiIT)#.*(?i:list|overdue|byHand|assign|technician)", ["SCRUM-36"]),
    (r"^Ticket(Test|ServiceTest|ControllerTest|ApiIT)#.*(?i:clos|maintenance)", ["SCRUM-37"]),
    (r"^VehicleTest#.*(?i:returnsToTheFleet|afterMaintenance|leaveMaintenance)", ["SCRUM-37"]),
]
STORY_RULES = [(re.compile(pattern), keys) for pattern, keys in STORY_RULES]


def stories_by_rule(case):
    """Story keys of the STORY_RULES that match this JUnit test case (empty for Cucumber scenarios)."""
    test_id = f"{case.get('classname', '').rsplit('.', 1)[-1]}#{case.get('name', '')}"
    return {key for pattern, keys in STORY_RULES if pattern.search(test_id) for key in keys}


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
    """Adds <properties><property name="requirements" .../></properties> to the test cases of a story."""
    linked = 0
    for suite in suites:
        for case in suite.iter("testcase"):
            keys = stories.get(case.get("name"), set()) | stories_by_rule(case)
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
    linked = add_requirements(merged, stories_by_scenario(cucumber) if cucumber else {})
    ET.ElementTree(merged).write(out_path, encoding="utf-8", xml_declaration=True)
    print(f"{len(merged)} test suites from {len(inputs)} files -> {out_path}; {linked} test cases linked to stories")


if __name__ == "__main__":
    main(sys.argv[1:])
