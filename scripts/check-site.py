#!/usr/bin/env python3
# Checks a running copy of the website: every page and file it links to, the not-found page, the
# security headers, no cookies from the server, no script but the site's own consent.js, the trailer's byte ranges and the
# download button. Needs only Python. Prints each problem and a PASS or FAIL line.
#   python3 scripts/check-site.py https://<address>
import re
import sys
import time
import urllib.error
import urllib.request
from urllib.parse import urljoin, urlsplit

HEADERS = ("content-security-policy", "strict-transport-security", "x-content-type-options", "referrer-policy")
problems = []


def get(url, headers=None):
    request = urllib.request.Request(url, headers={"User-Agent": "heirloom-site-check", **(headers or {})})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, response.headers, response.read()
    except urllib.error.HTTPError as error:
        return error.code, error.headers, error.read()


def wait_for(url):
    """A new address can take a minute to answer."""
    for _ in range(30):
        try:
            if get(url)[0] == 200:
                return
        except OSError:
            pass
        time.sleep(5)
    raise SystemExit(f"FAIL: {url} never answered")


def get_published(url):
    """Just after a publish, some files can be missing for a little while."""
    for _ in range(12):
        status, headers, body = get(url)
        if status == 200:
            break
        time.sleep(5)
    return status, headers, body


def check_page(base, url, links):
    status, headers, body = get_published(url)
    path = urlsplit(url).path
    if status != 200:
        problems.append(f"{path}: {status}")
        return
    if headers.get("set-cookie"):
        problems.append(f"{path}: sets a cookie")
    for name in HEADERS:
        if not headers.get(name):
            problems.append(f"{path}: no {name} header")
    if urlsplit(base).hostname.endswith(".workers.dev") and headers.get("x-robots-tag") != "noindex":
        problems.append(f"{path}: the preview isn't marked noindex")
    if "text/html" not in headers.get("content-type", ""):
        return
    text = body.decode("utf-8")
    if re.search(r'<script(?![^>]*(?:application/ld\+json|src="/consent\.js"))|cdn-cgi|<(?:img|source|video|iframe)[^>]+src="(?:https?:)?//', text):
        problems.append(f"{path}: has an unexpected script or loads something from another site")
    for link in re.findall(r'(?:href|src|poster)="([^"]+)"', text):
        target = urljoin(url, link.split("#")[0])
        if target.startswith(base):
            links.append(target)


def check_www(base):
    """www forwards to the same page without it. Its certificate can take a few minutes the first time."""
    url = base.replace("://", "://www.") + "/help/?from=www"
    for _ in range(36):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "heirloom-site-check"}),
                                        timeout=30) as response:
                if response.url != base + "/help/?from=www":
                    problems.append(f"www: ends at {response.url}")
                return
        except OSError:
            time.sleep(5)
    problems.append("www: no answer")


def main(base):
    base = base.rstrip("/")
    wait_for(base + "/")
    links, seen = [base + "/", base + "/sitemap.xml", base + "/robots.txt", base + "/site.css"], set()
    while links:
        url = links.pop()
        if url not in seen:
            seen.add(url)
            check_page(base, url, links)

    status, _, body = get(base + "/no-such-page/")
    if status != 404 or b'class="w missing"' not in body:
        problems.append(f"/no-such-page/: {status}, expected the not-found page")

    status, headers, body = get(base + "/assets/trailer.mp4", {"Range": "bytes=10-19"})
    if status != 206 or len(body) != 10 or not headers.get("content-range", "").startswith("bytes 10-19/"):
        problems.append(f"trailer range request: {status}, {len(body)} bytes")

    download = re.search(rb'href="(https://github\.com/[^"]+\.apk)"', get(base + "/")[2])
    status, _, body = get(download[1].decode(), {"Range": "bytes=0-1"}) if download else (0, None, b"")
    if status not in (200, 206) or body[:2] != b"PK":
        problems.append(f"download button: {status}, not an app file")

    if urlsplit(base).hostname == "heirloomgarden.app":
        check_www(base)

    print("\n".join(problems))
    print(f"{'FAIL' if problems else 'PASS'}: {len(seen)} addresses, {len(problems)} problems")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
