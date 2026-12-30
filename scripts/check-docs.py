#!/usr/bin/env python3
# Checks the docs layout that CLAUDE.md describes: allowed folders, every doc indexed, links and paths that
# resolve, and size budgets for files that sessions load whole. Prints each problem and a PASS or FAIL line.
# Run from anywhere: python3 scripts/check-docs.py
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)

# What may sit directly in docs/. A new top-level entry is an organizer call: add it here and to docs/README.md.
DOCS_TOP = {"README.md", "backlog.md", "build-the-right-thing.md", "code-style.md", "design-system.md", "glossary.md", "personas", "voice.md", "brand", "media", "decisions", "in-progress", "shipped"}
# What a feature folder under docs/in-progress/ or docs/shipped/ may hold.
FEATURE_ENTRIES = {"prd.md", "tech-spec.md", "release-notes.md", "design"}
# Budgets for files a session loads whole. Shipped docs are history, opened rarely, so they have none.
BUDGETS = [
    (re.compile(r"^docs/[^/]+\.md$"), 10_240),
    (re.compile(r"^docs/decisions/[^/]+\.md$"), 10_240),
    (re.compile(r"^docs/in-progress/[^/]+/[^/]+\.md$"), 15_360),
    (re.compile(r"^\.claude/.+\.md$"), 5_120),
    (re.compile(r"^CLAUDE\.md$"), 6_144),
]
INDEXES = ["docs/README.md", "docs/decisions/README.md"]
# Paths with a placeholder, such as docs/in-progress/<feature>/, are templates and aren't checked.
PATH_MENTION = re.compile(r"(?<![\w/.-])((?:docs|\.claude|scripts)/[\w./<>*-]*)")
MENTION_TYPES = (".md", ".kt", ".kts", ".xml", ".ps1", ".yml", ".py")

problems = []


def files():
    out = subprocess.run(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard"], capture_output=True, text=True, check=True
    ).stdout
    return sorted(f for f in out.splitlines() if os.path.exists(f))


def read(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def link_targets(path):
    base = os.path.dirname(path)
    for target in re.findall(r"\]\(([^)\s]+)\)", read(path)):
        if re.match(r"[a-z]+:|#|/", target):
            continue
        yield os.path.normpath(os.path.join(base, target.split("#", 1)[0]))


def check_layout(all_files):
    for f in all_files:
        parts = f.split("/")
        if parts[0] != "docs" or len(parts) < 2:
            continue
        if parts[1] not in DOCS_TOP:
            problems.append(f"{f}: docs/{parts[1]} isn't an allowed top-level entry (see DOCS_TOP)")
        elif parts[1] in ("in-progress", "shipped"):
            if len(parts) < 4 or parts[3] not in FEATURE_ENTRIES:
                problems.append(f"{f}: a feature folder holds only prd.md, tech-spec.md, release-notes.md and design/")
        elif parts[1] == "decisions" and (len(parts) != 3 or not f.endswith(".md")):
            problems.append(f"{f}: docs/decisions/ holds only area .md files")


def check_indexed(all_files):
    linked = set()
    for index in INDEXES:
        linked.update(link_targets(index))
    index_text = read("docs/README.md")
    for f in all_files:
        is_doc = f.startswith("docs/") and f.endswith(".md") and f not in INDEXES
        if is_doc and f not in linked:
            problems.append(f"{f}: not linked from docs/README.md or docs/decisions/README.md")
        is_tool = f.startswith("scripts/") or re.match(r"^\.claude/(agents/[^/]+\.md|skills/[^/]+/SKILL\.md)$", f)
        if is_tool:
            name = os.path.basename(f) if f.startswith("scripts/") else f.split("/")[2].removesuffix(".md")
            if name not in index_text:
                problems.append(f"{f}: not named in docs/README.md")
        if f.startswith("scripts/") and not read(f).lstrip().startswith(("#", "<#")):
            problems.append(f"{f}: open with a comment that says what the script does")


def check_references(all_files):
    for f in all_files:
        if f.endswith(".md"):
            for target in link_targets(f):
                if not os.path.exists(target):
                    problems.append(f"{f}: broken link to {target}")
        if f.endswith(MENTION_TYPES) and f != "scripts/check-docs.py":
            for path in PATH_MENTION.findall(read(f)):
                path = path.rstrip(".")
                if "<" not in path and "*" not in path and not os.path.exists(path):
                    problems.append(f"{f}: names {path}, which doesn't exist")


def check_budgets(all_files):
    for f in all_files:
        for pattern, limit in BUDGETS:
            size = os.path.getsize(f)
            if pattern.match(f) and size > limit:
                problems.append(f"{f}: {size // 1024} KB is over its {limit // 1024} KB budget; split it by subject")


all_files = files()
check_layout(all_files)
check_indexed(all_files)
check_references(all_files)
check_budgets(all_files)
for p in problems:
    print(p)
print(f"FAIL: {len(problems)} docs problem(s)." if problems else "PASS: docs layout is clean.")
sys.exit(1 if problems else 0)
