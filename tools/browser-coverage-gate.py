#!/usr/bin/env python3
"""Fail unless a browser run covered every range it reported.

The figure per file is the thing to read: V8 records coverage only for the functions a page
entered, so a total is not comparable across changes. What is comparable is a file against itself:
if the page enters a function and leaves one of its ranges at zero, that is a gap, and this gate
refuses it. No exclusions, no threshold below the whole report, and a missing report is a failure
rather than "not measured yet".

    python3 tools/browser-coverage-gate.py coverage-browser.json [more reports...]

A report names its files as `file` (the page's own paths) or `url` (what the browser asked for);
either is read.

A range the browser provably cannot reach is listed in tools/browser-coverage-limits.json with the
reason and the call path that proves it. The rule that file states, and this gate enforces: a gap
that is not listed is a failure, and an entry is deleted the moment its range becomes reachable -
so a listed range that is now covered fails too.

The shape is denting's (tools/browser-coverage-gate.py), the same harness on the same class of
problem, rather than a second shape for the same question.
"""
import json
import pathlib
import sys

LIMITS = pathlib.Path(__file__).with_name("browser-coverage-limits.json")


def load_limits():
    if not LIMITS.exists():
        return {}
    data = json.loads(LIMITS.read_text())
    listed = {}
    for entry in data.get("limits", []):
        listed[(entry["file"], entry["startOffset"], entry["endOffset"])] = entry
    return listed


def name_of(entry):
    return entry.get("file") or entry.get("url") or "(unnamed)"


def main(paths):
    if not paths:
        print("browser coverage gate: no report named, so nothing was measured")
        return 1

    limits = load_limits()
    seen = set()
    failures = 0
    total_files = 0
    for raw in paths:
        path = pathlib.Path(raw)
        if not path.exists():
            print(f"browser coverage gate: {path} is missing; the run that writes it did not")
            failures += 1
            continue
        report = json.loads(path.read_text())
        files = report.get("files") or []
        if not files:
            print(f"browser coverage gate: {path} names no files, so it measured nothing")
            failures += 1
            continue
        total_files += len(files)
        print(f"{path}:")
        for entry in files:
            print(f"  {name_of(entry)} {entry['covered']}/{entry['total']}")
            for gap in entry.get("gaps", []):
                key = (name_of(entry), gap["startOffset"], gap["endOffset"])
                seen.add(key)
                if key in limits:
                    print(f"    known limit at {gap['startOffset']}-{gap['endOffset']}: {limits[key]['why']}")
                else:
                    print(f"    GAP at {gap['startOffset']}-{gap['endOffset']}: not listed in the limits file")
                    failures += 1

    for key, entry in limits.items():
        if key not in seen:
            print(
                f"browser coverage gate: the limits file names {key[0]} {key[1]}-{key[2]}, "
                "which is covered or gone now; delete that entry"
            )
            failures += 1

    if failures:
        print(f"browser coverage gate: {failures} gap(s); every range has to be covered")
        return 1
    if limits:
        print(
            f"browser coverage gate: {total_files} files, every range covered except the "
            f"{len(limits)} written limit(s)"
        )
    else:
        print(f"browser coverage gate: {total_files} files, every range covered")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
