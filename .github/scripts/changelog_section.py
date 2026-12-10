#!/usr/bin/env python3
"""Print the CHANGELOG.md section of one version, e.g. `## [2.0.0]`, without its heading.

Usage: changelog_section.py CHANGELOG.md 2.0.0
Exits with code 1 when the version has no section or the section is empty.
"""
import re
import sys


def section(text, version):
    heading = re.compile(r"^## \[(.+?)\]")
    lines, inside = [], False
    for line in text.splitlines():
        match = heading.match(line)
        if match:
            if inside:
                break
            inside = match.group(1) == version
            continue
        if inside:
            lines.append(line)
    return "\n".join(lines).strip()


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    path, version = sys.argv[1], sys.argv[2].lstrip("v")
    with open(path, encoding="utf-8") as f:
        notes = section(f.read(), version)
    if not notes:
        sys.stderr.write("No changelog section for %s in %s\n" % (version, path))
        sys.exit(1)
    print(notes)


if __name__ == "__main__":
    main()
