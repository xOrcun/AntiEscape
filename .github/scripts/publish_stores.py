#!/usr/bin/env python3
"""Upload a release jar to Modrinth and Hangar.

Each store is used only when its token is set, so the release workflow works without them.

Environment:
  MODRINTH_TOKEN    Modrinth personal access token (scopes: VERSION_CREATE, PROJECT_READ)
  MODRINTH_PROJECT  Modrinth project slug or id (default: antiescape)
  HANGAR_API_KEY    Hangar API key (permission: create_version)
  HANGAR_PROJECT    Hangar project slug (default: AntiEscape)
  MIN_MC_VERSION    Oldest supported Minecraft version (default: 1.16.5)

A version that already exists on a store is skipped, so the workflow can be re-run safely.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid

USER_AGENT = "AntiEscape-release-ci (github.com/xOrcun/AntiEscape)"
MODRINTH_API = "https://api.modrinth.com/v2"
HANGAR_API = "https://hangar.papermc.io/api/v1"
MODRINTH_LOADERS = ["bukkit", "spigot", "paper", "purpur", "folia"]


class HttpError(Exception):
    def __init__(self, status, body):
        super().__init__("HTTP %d: %s" % (status, body[:500]))
        self.status = status


def request(method, url, headers=None, body=None):
    req = urllib.request.Request(url, data=body, method=method)
    req.add_header("User-Agent", USER_AGENT)
    for key, value in (headers or {}).items():
        req.add_header(key, value)
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            return resp.status, resp.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as e:
        raise HttpError(e.code, e.read().decode("utf-8", "replace"))


def get_json(url, headers=None):
    return json.loads(request("GET", url, headers)[1])


def multipart(parts):
    """parts: list of (name, filename or None, content type, bytes)."""
    boundary = "----antiescape" + uuid.uuid4().hex
    out = bytearray()
    for name, filename, ctype, data in parts:
        out += ("--%s\r\n" % boundary).encode()
        disposition = 'form-data; name="%s"' % name
        if filename:
            disposition += '; filename="%s"' % filename
        out += ("Content-Disposition: %s\r\n" % disposition).encode()
        out += ("Content-Type: %s\r\n\r\n" % ctype).encode()
        out += data + b"\r\n"
    out += ("--%s--\r\n" % boundary).encode()
    return "multipart/form-data; boundary=" + boundary, bytes(out)


def version_key(v):
    """'1.16.5' -> (1, 16, 5); None for snapshots and other non-release names."""
    if not re.fullmatch(r"\d+(\.\d+)*", v):
        return None
    parts = [int(p) for p in v.split(".")]
    return tuple(parts + [0] * (3 - len(parts)))


def at_least(versions, minimum):
    low = version_key(minimum)
    keep = [v for v in versions if version_key(v) is not None and version_key(v) >= low]
    return sorted(set(keep), key=version_key)


def release_type(version):
    lower = version.lower()
    if "alpha" in lower or "snapshot" in lower:
        return "alpha"
    if "-" in lower:
        return "beta"
    return "release"


# ---------------------------------------------------------------- Modrinth

def modrinth(args, notes, jar_bytes, jar_name):
    token = os.environ.get("MODRINTH_TOKEN", "").strip()
    if not token:
        print("Modrinth: MODRINTH_TOKEN not set, skipped.")
        return True
    auth = {"Authorization": token}
    project = os.environ.get("MODRINTH_PROJECT", "").strip() or "antiescape"
    try:
        project_id = get_json("%s/project/%s" % (MODRINTH_API, project), auth)["id"]
        existing = get_json("%s/project/%s/version" % (MODRINTH_API, project_id), auth)
        if any(v.get("version_number") == args.version for v in existing):
            print("Modrinth: version %s already exists, skipped." % args.version)
            return True

        tags = get_json("%s/tag/game_version" % MODRINTH_API)
        game_versions = at_least([t["version"] for t in tags if t.get("version_type") == "release"],
                                 args.min_mc)
        data = {
            "name": "AntiEscape " + args.version,
            "version_number": args.version,
            "changelog": notes,
            "dependencies": [],
            "game_versions": game_versions,
            "version_type": release_type(args.version),
            "loaders": MODRINTH_LOADERS,
            "featured": True,
            "project_id": project_id,
            "file_parts": ["file"],
            "primary_file": "file",
        }
        print("Modrinth: %s, %d game versions (%s ... %s), loaders %s"
              % (data["version_type"], len(game_versions), game_versions[0], game_versions[-1],
                 ", ".join(MODRINTH_LOADERS)))
        if args.dry_run:
            print("Modrinth: dry run, not uploaded.")
            return True
        ctype, body = multipart([
            ("data", None, "application/json", json.dumps(data).encode()),
            ("file", jar_name, "application/java-archive", jar_bytes),
        ])
        _, resp = request("POST", MODRINTH_API + "/version",
                          dict(auth, **{"Content-Type": ctype}), body)
        version_id = json.loads(resp).get("id", "?")
        print("Modrinth: uploaded https://modrinth.com/plugin/%s/version/%s" % (project, version_id))
        return True
    except (HttpError, KeyError, ValueError, urllib.error.URLError) as e:
        print("::error::Modrinth upload failed: %s" % e)
        return False


# ---------------------------------------------------------------- Hangar

def hangar(args, notes, jar_bytes, jar_name):
    key = os.environ.get("HANGAR_API_KEY", "").strip()
    if not key:
        print("Hangar: HANGAR_API_KEY not set, skipped.")
        return True
    project = os.environ.get("HANGAR_PROJECT", "").strip() or "AntiEscape"
    try:
        _, resp = request("POST", "%s/authenticate?apiKey=%s"
                          % (HANGAR_API, urllib.request.quote(key, safe="")))
        jwt = json.loads(resp)["token"]

        try:
            request("GET", "%s/projects/%s/versions/%s" % (HANGAR_API, project, args.version),
                    {"Authorization": jwt})
            print("Hangar: version %s already exists, skipped." % args.version)
            return True
        except HttpError as e:
            if e.status != 404:
                raise

        groups = get_json("%s/platforms/PAPER/versions" % HANGAR_API)
        names = []
        for group in groups:
            names += group.get("subVersions") or [group["version"]]
        paper_versions = at_least(names, args.min_mc)
        channel = "Release" if release_type(args.version) == "release" else "Snapshot"
        data = {
            "version": args.version,
            "channel": channel,
            "description": notes,
            "files": [{"platforms": ["PAPER"]}],
            "platformDependencies": {"PAPER": paper_versions},
            "pluginDependencies": {},
        }
        print("Hangar: channel %s, %d Paper versions (%s ... %s)"
              % (channel, len(paper_versions), paper_versions[0], paper_versions[-1]))
        if args.dry_run:
            print("Hangar: dry run, not uploaded.")
            return True
        ctype, body = multipart([
            ("versionUpload", None, "application/json", json.dumps(data).encode()),
            ("files", jar_name, "application/java-archive", jar_bytes),
        ])
        url = "%s/projects/%s/upload" % (HANGAR_API, project)
        # The API docs describe a bearer token; older clients send the bare JWT. Try both.
        try:
            _, resp = request("POST", url, {"Authorization": jwt, "Content-Type": ctype}, body)
        except HttpError as e:
            if e.status not in (401, 403):
                raise
            _, resp = request("POST", url, {"Authorization": "Bearer " + jwt,
                                            "Content-Type": ctype}, body)
        print("Hangar: uploaded %s" % json.loads(resp).get("url", "(no url returned)"))
        return True
    except (HttpError, KeyError, ValueError, urllib.error.URLError) as e:
        print("::error::Hangar upload failed: %s" % e)
        return False


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", required=True)
    parser.add_argument("--jar", required=True)
    parser.add_argument("--notes", required=True, help="Markdown file with the release notes")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    args.min_mc = os.environ.get("MIN_MC_VERSION", "").strip() or "1.16.5"

    with open(args.notes, encoding="utf-8") as f:
        notes = f.read().strip()
    with open(args.jar, "rb") as f:
        jar_bytes = f.read()
    jar_name = os.path.basename(args.jar)

    ok = modrinth(args, notes, jar_bytes, jar_name)
    ok = hangar(args, notes, jar_bytes, jar_name) and ok
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
