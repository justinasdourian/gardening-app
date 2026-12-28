#!/usr/bin/env python3
# Builds the website from site/ into build/site, and with --serve shows it on this computer.
# Needs only Python. Run from anywhere:
#   python scripts/build-site.py                 build
#   python scripts/build-site.py --release       build, and fail if a fact is still missing
#   python scripts/build-site.py --serve         build, then serve on http://localhost:8765
#   python scripts/build-site.py --serve --lan   also reachable from a phone on the same Wi-Fi
import argparse
import json
import re
import shutil
import socket
import sys
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parent.parent
SITE = ROOT / "site"
OUT = ROOT / "build" / "site"
sys.path.insert(0, str(SITE / "src"))

import page_features  # noqa: E402
import page_home  # noqa: E402
import page_text  # noqa: E402
from layout import Site  # noqa: E402
from words import Words  # noqa: E402


def build():
    settings = json.loads((SITE / "site.json").read_text(encoding="utf-8"))
    words = Words((SITE / "copy.md").read_text(encoding="utf-8"), settings["domain"])
    site = Site(words, SITE / "static", settings["analytics_id"])
    pages = {"/": page_home.home(site)}
    for key in page_features.FEATURES:
        path, text = page_features.feature(site, key)
        pages[path] = text
    pages["/ai-assistance/"] = page_features.assistance(site)
    pages["/help/"] = page_text.help_page(site)
    pages["/about/"] = page_text.about(site)
    pages["/privacy/"] = page_text.privacy(site)

    shutil.rmtree(OUT, ignore_errors=True)
    shutil.copytree(SITE / "static", OUT)
    for path, text in pages.items():
        folder = OUT / path.strip("/")
        folder.mkdir(parents=True, exist_ok=True)
        _write(folder / "index.html", text)
    _write(OUT / "404.html", page_text.not_found(site))
    urls = "".join(f"<url><loc>{site.origin}{path}</loc></url>\n" for path in pages)
    _write(OUT / "sitemap.xml", '<?xml version="1.0" encoding="UTF-8"?>\n'
           f'<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n{urls}</urlset>\n')
    _write(OUT / "robots.txt", f"User-agent: *\nAllow: /\n\nSitemap: {site.origin}/sitemap.xml\n")
    print(f"Built {len(pages) + 1} pages into {OUT.relative_to(ROOT)}")


def _write(path, text):
    path.write_text(text, encoding="utf-8", newline="\n")


class Handler(SimpleHTTPRequestHandler):
    """Serves the built site the way the real host will: 404.html, no file listings, video seeking."""

    extensions_map = {**SimpleHTTPRequestHandler.extensions_map, ".webp": "image/webp", ".ttf": "font/ttf",
                      ".svg": "image/svg+xml", ".mp4": "video/mp4"}

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()

    def list_directory(self, path):
        self.send_error(404)

    def send_error(self, code, message=None, explain=None):
        if code != 404:
            return super().send_error(code, message, explain)
        body = (OUT / "404.html").read_bytes()
        self.send_response(404)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def do_GET(self):
        """Answers byte ranges, which browsers need to play and seek the trailer."""
        asked = re.fullmatch(r"bytes=(\d*)-(\d*)", self.headers.get("Range", ""))
        file = Path(self.translate_path(self.path))
        if not asked or not any(asked.groups()) or not file.is_file():
            return super().do_GET()
        size = file.stat().st_size
        first, last = asked.groups()
        start = int(first) if first else max(size - int(last), 0)
        end = min(int(last), size - 1) if first and last else size - 1
        if start > end:
            self.send_response(416)
            self.send_header("Content-Range", f"bytes */{size}")
            self.end_headers()
            return
        self.send_response(206)
        self.send_header("Content-Type", self.guess_type(str(file)))
        self.send_header("Content-Range", f"bytes {start}-{end}/{size}")
        self.send_header("Content-Length", str(end - start + 1))
        self.send_header("Accept-Ranges", "bytes")
        self.end_headers()
        with file.open("rb") as source:
            source.seek(start)
            self.wfile.write(source.read(end - start + 1))

    def handle(self):
        try:
            super().handle()
        except ConnectionError:
            pass  # a browser that stops loading the video closes the connection


def serve(port, lan):
    server = ThreadingHTTPServer(("0.0.0.0" if lan else "127.0.0.1", port), partial(Handler, directory=str(OUT)))
    print(f"On this computer: http://localhost:{port}")
    if lan:
        print(f"On the same Wi-Fi: http://{_wifi_address()}:{port}")
    print("Press Ctrl+C to stop.", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


def _wifi_address():
    """The address this computer uses to reach the network. No data is sent."""
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as probe:
        probe.connect(("192.0.2.1", 80))
        return probe.getsockname()[0]


if __name__ == "__main__":
    options = argparse.ArgumentParser(description="Build the website, and optionally serve it.")
    options.add_argument("--serve", action="store_true")
    options.add_argument("--release", action="store_true", help="fail if a page still has a missing fact")
    options.add_argument("--lan", action="store_true", help="with --serve, let devices on this network connect")
    options.add_argument("--port", type=int, default=8765)
    args = options.parse_args()
    build()
    if args.release:
        missing = [str(p.relative_to(OUT)) for p in OUT.rglob("*.html") if "<mark>" in p.read_text(encoding="utf-8")]
        if missing:
            raise SystemExit(f"Still missing a fact (see the [brackets] in site/copy.md): {', '.join(missing)}")
    if args.serve:
        serve(args.port, args.lan)
