#!/usr/bin/env python3
"""Sync a challenge's store pages (Modrinth, Hangar) from the repo.

Usage:
  scripts/ci/sync-pages.py <category>/<slug> [--ref SHA] [--submit-review] [--dry-run] [--print-page]

What it syncs, from <category>/<slug>/:
  README.md          page text, the part between <!-- page:start --> and <!-- page:end -->
  gradle.properties  modrinth.id, hangar.id, page.summary, page.categories,
                     page.client-side, page.server-side
  assets/icon.png    Modrinth icon
  assets/gallery*.png  Modrinth gallery (first one is featured). Gallery images that
                     aren't in assets/ are removed.

Modrinth: text, summary, categories, license, links, sides, icon, gallery.
  --submit-review submits a draft project for review (needs at least one version).
Hangar: the main page text. Its icon, description and links have no public API.

Tokens come from MODRINTH_TOKEN and HANGAR_API_KEY. A platform without a project id
or token is skipped. --dry-run only reads and prints what it would change.

Logs: one line per API call (method, path, HTTP status, time; never tokens or query
strings), and a summary table in the GitHub Actions run (GITHUB_STEP_SUMMARY).
"""

import argparse
import hashlib
import json
import os
import posixpath
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPO = os.environ.get("GITHUB_REPOSITORY", "streamwizard/minecraft-challenges")
DISCORD = "https://discord.streamwizard.org"
WEBSITE = "https://streamwizard.org"
LICENSE = "MIT"
USER_AGENT = f"{REPO} page sync (https://github.com/{REPO})"
MODRINTH_API = "https://api.modrinth.com/v2"
HANGAR_API = "https://hangar.papermc.io/api/v1"

PAGE_START = "<!-- page:start -->"
PAGE_END = "<!-- page:end -->"


IN_ACTIONS = os.environ.get("GITHUB_ACTIONS") == "true"
SUMMARY = []  # (platform, item, result) rows for the run summary
CHALLENGE = ""


def report(platform, item, result):
    """Log a result and keep it for the run summary."""
    print(f"  {platform} {item}: {result}")
    SUMMARY.append((platform, item, result))


def write_summary(error=None):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not path:
        return
    cell = lambda text: str(text).replace("|", "\\|").replace("\n", " ")
    lines = [f"### Store pages: `{CHALLENGE}`", ""]
    if error:
        lines += [f"**Failed:** {cell(error)}", ""]
    if SUMMARY:
        lines += ["| Platform | What | Result |", "|---|---|---|"]
        lines += [f"| {cell(p)} | {cell(i)} | {cell(r)} |" for p, i, r in SUMMARY]
    with open(path, "a") as out:
        out.write("\n".join(lines) + "\n\n")


def group(title):
    if IN_ACTIONS:
        print(f"::endgroup::\n::group::{title}" if group.open else f"::group::{title}")
        group.open = True
    else:
        print(title)


group.open = False


def fail(message):
    if group.open:
        print("::endgroup::")
        group.open = False
    print(f"::error::{message}", file=sys.stderr)
    write_summary(error=message)
    sys.exit(1)


def read_properties(path):
    props = {}
    for line in path.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith(("#", "!")) or "=" not in line:
            continue
        key, value = line.split("=", 1)
        props[key.strip()] = value.strip()
    return props


def page_text(challenge_dir, rel_dir, ref):
    """The README part between the page markers, with links that work outside GitHub."""
    readme = (challenge_dir / "README.md").read_text()
    if PAGE_START not in readme or PAGE_END not in readme:
        fail(f"{rel_dir}/README.md needs {PAGE_START} and {PAGE_END} around the store page text")
    text = readme.split(PAGE_START, 1)[1].split(PAGE_END, 1)[0].strip()

    def absolute(url, image):
        if re.match(r"^([a-z][a-z0-9+.-]*:|#|//)", url, re.I):
            return url
        path, _, anchor = url.partition("#")
        path = posixpath.normpath(posixpath.join(rel_dir, path))
        if image:
            full = f"https://raw.githubusercontent.com/{REPO}/{ref}/{path}"
        else:
            full = f"https://github.com/{REPO}/blob/main/{path}"
        return f"{full}#{anchor}" if anchor else full

    text = re.sub(
        r"(!?)\[([^\]]*)\]\(([^)\s]+)((?:\s+\"[^\"]*\")?)\)",
        lambda m: f"{m[1]}[{m[2]}]({absolute(m[3], m[1] == '!')}{m[4]})",
        text,
    )
    text = re.sub(
        r"(<img\b[^>]*\bsrc=\")([^\"]+)(\")",
        lambda m: f"{m[1]}{absolute(m[2], True)}{m[3]}",
        text,
    )

    source = f"https://github.com/{REPO}/tree/main/{rel_dir}"
    footer = (
        "## Support and ideas\n\n"
        f"Questions, problems or a challenge idea? Open a ticket in the [StreamWizard Discord]({DISCORD}).\n\n"
        f"Made by [StreamWizard]({WEBSITE}), for streamers by streamers. "
        f"Open source on [GitHub]({source}) under the MIT license."
    )
    return f"{text}\n\n---\n\n{footer}\n", source


def request(method, url, *, token=None, auth_scheme=None, body=None, content_type=None):
    headers = {"User-Agent": USER_AGENT}
    if token:
        headers["Authorization"] = f"{auth_scheme} {token}" if auth_scheme else token
    data = None
    if body is not None:
        if isinstance(body, (bytes, bytearray)):
            data = bytes(body)
            headers["Content-Type"] = content_type or "application/octet-stream"
        else:
            data = json.dumps(body).encode()
            headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    # Log the path only: query strings can hold secrets (Hangar's apiKey).
    parsed = urllib.parse.urlsplit(url)
    target = f"{parsed.netloc}{parsed.path}"
    started = time.monotonic()
    try:
        with urllib.request.urlopen(req, timeout=60) as response:
            raw = response.read()
            is_json = "json" in (response.headers.get("Content-Type") or "")
            log_call(method, target, response.status, started, response.headers)
    except urllib.error.HTTPError as error:
        log_call(method, target, error.code, started, error.headers)
        detail = error.read().decode(errors="replace")[:500]
        fail(f"{method} {target} failed: HTTP {error.code} {detail}")
    except (urllib.error.URLError, TimeoutError) as error:
        print(f"    {method} {target} -> no response ({time.monotonic() - started:.2f}s)")
        fail(f"{method} {target} failed: {getattr(error, 'reason', error)}")
    if not raw:
        return None
    return json.loads(raw) if is_json else raw.decode(errors="replace")


def log_call(method, target, status, started, headers):
    line = f"    {method} {target} -> {status} ({time.monotonic() - started:.2f}s)"
    remaining = headers.get("X-Ratelimit-Remaining") if headers else None
    if remaining is not None:
        line += f", rate limit left {remaining}"
    print(line)


def sha1(path):
    return hashlib.sha1(path.read_bytes()).hexdigest()


def sync_modrinth(project_id, token, props, category, challenge_dir, body, source, submit_review, dry_run):
    api = f"{MODRINTH_API}/project/{urllib.parse.quote(project_id)}"
    group(f"Modrinth: {project_id}")
    project = request("GET", api, token=token)
    print(f"  {project['title']} ({project['status']})")
    would = "would " if dry_run else ""

    if category == "plugins":
        client_side, server_side = "unsupported", "required"
    else:
        client_side, server_side = "required", "optional"
    client_side = props.get("page.client-side") or client_side
    server_side = props.get("page.server-side") or server_side

    changes = {
        "body": body,
        "license_id": LICENSE,
        "source_url": source,
        "issues_url": f"https://github.com/{REPO}/issues",
        "discord_url": DISCORD,
        "client_side": client_side,
        "server_side": server_side,
    }
    if props.get("page.summary"):
        changes["description"] = props["page.summary"]
    categories = [c.strip() for c in props.get("page.categories", "").split(",") if c.strip()]
    if categories:
        changes["categories"] = categories

    current_license = (project.get("license") or {}).get("id")
    diff = {
        key: value
        for key, value in changes.items()
        if (current_license if key == "license_id" else project.get(key)) != value
    }
    if diff:
        if not dry_run:
            request("PATCH", api, token=token, body=diff)
        report("Modrinth", "page", f"{would}update {', '.join(sorted(diff))}")
    else:
        report("Modrinth", "page", "up to date")

    icon = challenge_dir / "assets" / "icon.png"
    if icon.exists():
        if sha1(icon) in (project.get("icon_url") or ""):
            report("Modrinth", "icon", "up to date")
        else:
            if not dry_run:
                request("PATCH", f"{api}/icon?ext=png", token=token, body=icon.read_bytes(), content_type="image/png")
            report("Modrinth", "icon", f"{would}upload assets/icon.png")

    images = sorted((challenge_dir / "assets").glob("gallery*.png"))
    if images:
        wanted = {sha1(image): (index, image) for index, image in enumerate(images)}
        existing = project.get("gallery") or []
        for item in existing:
            url = item.get("raw_url") or item.get("url") or ""
            if not any(digest in url for digest in wanted):
                if not dry_run:
                    query = urllib.parse.urlencode({"url": item["url"]})
                    request("DELETE", f"{api}/gallery?{query}", token=token)
                report("Modrinth", "gallery", f"{would}remove {url.rsplit('/', 1)[-1]} (not in assets/)")
        for digest, (index, image) in wanted.items():
            if any(digest in (item.get("raw_url") or item.get("url") or "") for item in existing):
                report("Modrinth", "gallery", f"{image.name} up to date")
                continue
            if not dry_run:
                query = urllib.parse.urlencode({"ext": "png", "featured": str(index == 0).lower(), "ordering": index})
                request("POST", f"{api}/gallery?{query}", token=token, body=image.read_bytes(), content_type="image/png")
            report("Modrinth", "gallery", f"{would}upload {image.name}")

    if submit_review:
        if project["status"] in ("draft", "rejected"):
            if not dry_run:
                request("PATCH", api, token=token, body={"status": "processing"})
            report("Modrinth", "review", f"{would}submit for review")
        else:
            report("Modrinth", "review", f"not needed ({project['status']})")


def sync_hangar(project_id, api_key, body, dry_run):
    group(f"Hangar: {project_id}")
    auth = request("POST", f"{HANGAR_API}/authenticate?{urllib.parse.urlencode({'apiKey': api_key})}")
    token = auth["token"]
    slug = urllib.parse.quote(project_id)
    current = request("GET", f"{HANGAR_API}/pages/main/{slug}", token=token, auth_scheme="Bearer")
    if isinstance(current, str) and current.strip() == body.strip():
        report("Hangar", "page", "up to date")
        return
    if not dry_run:
        request("PATCH", f"{HANGAR_API}/pages/editmain/{slug}", token=token, auth_scheme="Bearer", body={"content": body})
    report("Hangar", "page", f"{'would ' if dry_run else ''}update main page")


def main():
    parser = argparse.ArgumentParser(description="Sync a challenge's Modrinth and Hangar pages from the repo.")
    parser.add_argument("challenge", help="challenge folder, e.g. plugins/random-letter-blocks")
    parser.add_argument("--ref", default="main", help="git ref (commit SHA) for images in the page (default: main)")
    parser.add_argument("--submit-review", action="store_true", help="submit a draft Modrinth project for review")
    parser.add_argument("--dry-run", action="store_true", help="only print what would change")
    parser.add_argument("--print-page", action="store_true", help="print the page text and exit")
    args = parser.parse_args()

    global CHALLENGE
    rel_dir = args.challenge.strip("/")
    CHALLENGE = rel_dir
    challenge_dir = ROOT / rel_dir
    category = rel_dir.split("/")[0]
    if not re.fullmatch(r"(plugins|mods)/[a-z0-9][a-z0-9-]*", rel_dir) or not (challenge_dir / "build.gradle.kts").exists():
        fail(f"{rel_dir} is not a challenge folder (plugins/<slug> or mods/<slug>)")

    props = read_properties(challenge_dir / "gradle.properties")
    body, source = page_text(challenge_dir, rel_dir, args.ref)
    if args.print_page:
        print(body, end="")
        return

    modrinth_id = props.get("modrinth.id")
    modrinth_token = os.environ.get("MODRINTH_TOKEN")
    if modrinth_id and modrinth_token:
        sync_modrinth(modrinth_id, modrinth_token, props, category, challenge_dir, body, source,
                      args.submit_review, args.dry_run)
    else:
        report("Modrinth", "sync", f"skipped ({'no MODRINTH_TOKEN' if modrinth_id else 'no modrinth.id'})")

    hangar_id = props.get("hangar.id")
    hangar_key = os.environ.get("HANGAR_API_KEY")
    if category == "plugins" and hangar_id and hangar_key:
        sync_hangar(hangar_id, hangar_key, body, args.dry_run)
    elif category == "plugins":
        report("Hangar", "sync", f"skipped ({'no HANGAR_API_KEY' if hangar_id else 'no hangar.id'})")

    if group.open:
        print("::endgroup::")
    if args.dry_run:
        print("Dry run: nothing changed.")
    write_summary()


if __name__ == "__main__":
    main()
