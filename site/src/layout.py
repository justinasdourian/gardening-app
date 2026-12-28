"""The parts every page shares: the document head, header, footer, images and small components."""

import re
import struct

from words import DOWNLOAD_URL, REPO_URL

# Menu order. The labels come from copy.md, in the same order.
MENU_PATHS = ["/garden-map/", "/seeds/", "/reminders/", "/harvests/", "/help/"]
FOOTER_PATHS = [[*MENU_PATHS[:4], "/ai-assistance/"], ["/help/", "/about/", "/privacy/"]]


class Site:
    def __init__(self, words, static, analytics_id):
        self.words = words
        self.analytics_id = analytics_id  # empty means no analytics, no banner and no settings link
        self.static = static
        self.origin = f"https://{words.domain}"

    def img(self, name, alt="", cls="", lazy=True):
        width, height = _size(self.static / "assets" / name)
        cls_attr = f' class="{cls}"' if cls else ""
        loading = ' loading="lazy"' if lazy else ""
        return f'<img src="/assets/{name}" alt="{alt}" width="{width}" height="{height}"{cls_attr}{loading}>'

    def cta(self):
        """The download button, with the link to the app's source under it."""
        return (f'<div class="download"><a class="btn full" href="{DOWNLOAD_URL}">{self.words.html("cta")}</a>'
                f'<a class="more" href="{REPO_URL}">{self.words.html("cta.code")}</a></div>')

    def page(self, path, title, description, body, head_extra=""):
        url = self.origin + path
        meta = f'<meta name="description" content="{description}">' if description else ""
        if path == "/404.html":
            meta += '\n<meta name="robots" content="noindex">'
        else:
            meta += f"""
<link rel="canonical" href="{url}">
<meta property="og:type" content="website">
<meta property="og:title" content="{title}">
<meta property="og:description" content="{description}">
<meta property="og:url" content="{url}">
<meta property="og:image" content="{self.origin}/assets/share.png">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta name="twitter:card" content="summary_large_image">"""
        return _EMPTY.sub("", f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
{meta}
<link rel="icon" href="/assets/mark-clean.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="/assets/apple-touch-icon.png">
<link rel="stylesheet" href="/site.css">{self._analytics()}{head_extra}
</head>
<body>
{self._banner()}
{self._header(path)}
{body}
{self._footer()}
</body>
</html>
""")

    def _analytics(self):
        if not self.analytics_id:
            return ""
        return f'\n<script src="/consent.js" data-id="{self.analytics_id}" data-host="{self.words.domain}" defer></script>'

    def _banner(self):
        """Hidden until consent.js shows it, fixed to the bottom of the screen."""
        if not self.analytics_id:
            return ""
        words = self.words
        return f"""<div id="consent" class="consent" role="region" aria-label="{words.plain("consent.label")}" tabindex="-1" hidden>
<div class="w"><p>{words.html("consent.text")} <a href="/privacy/#this-website">{words.html("consent.link")}</a></p>
<div class="choices"><button type="button" class="accept" data-consent="granted">{words.html("consent.accept")}</button>
<button type="button" class="decline" data-consent="denied">{words.html("consent.decline")}</button></div></div>
</div>"""

    def _header(self, path):
        labels = [label.strip() for label in self.words.raw("nav").split(" / ")]
        if len(labels) != len(MENU_PATHS):
            raise SystemExit(f"copy.md 'nav' needs {len(MENU_PATHS)} labels")
        items = "".join(
            f'<a href="{href}"{_current(href, path)}>{label}</a>' for label, href in zip(labels, MENU_PATHS)
        )
        return f"""<header class="w hd">
<a class="home" href="/" aria-label="{self.words.plain("nav.logo.label")}">{self.img("mark-clean.svg", cls="mark", lazy=False)}{self.img("logo-stack.svg", cls="logo", lazy=False)}</a>
<nav class="nav" aria-label="Main">{items}</nav>
<a class="btn small" href="#get">{self.words.html("nav.button")}</a>
</header>"""

    def _get(self):
        """The download block that ends every page. The header's button jumps here."""
        words = self.words
        return f"""<section id="get" class="w get-block">
<h2>{words.html("get.h2")}</h2>
<div class="get">
<section><h3>{words.html("get.android.h3")}</h3><p>{words.html("get.android.body")}</p>{self.cta()}<a class="more" href="/help/#install">{words.html("get.android.link")}</a>{self.img("get-android.svg", cls="bed-art desktop")}</section>
<section><h3>{words.html("get.iphone.h3")}</h3><p>{words.html("get.iphone.body")}</p>{self.img("get-iphone.svg", cls="bed-art")}</section>
<section class="desktop"><h3>{words.html("get.qr.h3")}</h3><p>{words.html("get.qr.body")}</p>{self.img("qr.svg", words.plain("get.qr.alt"), cls="qr")}</section>
</div>
</section>"""

    def _footer(self):
        columns = [part.split(", ") for part in self.words.raw("footer.links").split(" / ")]
        if [len(c) for c in columns] != [len(c) for c in FOOTER_PATHS]:
            raise SystemExit("copy.md 'footer.links' doesn't match the footer's pages")
        cols = [
            "".join(f'<a href="{h}">{t}</a>' for t, h in zip(labels, paths))
            for labels, paths in zip(columns, FOOTER_PATHS)
        ]
        if self.analytics_id:
            cols[-1] += f'<button type="button" id="cookie-settings" hidden>{self.words.html("footer.cookies")}</button>'
        links = "".join(f'<div class="col">{col}</div>' for col in cols)
        return f"""<footer>
{self._get()}
<div class="soil" aria-hidden="true"></div>
<div class="w foot"><p>{self.words.html("footer.definition")}</p>{links}</div>
</footer>"""


def questions(pairs):
    """pairs are (question, answer html, element id or None)."""
    out = []
    for question, answer, anchor in pairs:
        anchor_attr = f' id="{anchor}"' if anchor else ""
        if not question:
            continue
        out.append(f'<div class="qa"{anchor_attr}><h3>{question}</h3>{answer}</div>')
    return "".join(out)


# Elements that copy.md left without text.
_EMPTY = re.compile(r'<(h1|h2|h3|p|li)(?: [^>]*)?></\1>\n?|<a class="more" [^>]*></a>')

ARROW = (
    '<svg width="36" height="26" viewBox="0 0 56 40" fill="none" stroke="currentColor" stroke-width="6" '
    'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 20h46M34 5l16 15-16 15"/></svg>'
)


def next_link(label, href):
    if not label:
        return ""
    return f'<div class="w"><a class="next" href="{href}"><span>{label}</span>{ARROW}</a></div>'


def _current(href, path):
    return ' aria-current="page"' if href == path else ""


def _size(path):
    """Pixel size of an SVG or WebP, so the page doesn't jump while images load."""
    data = path.read_bytes()
    if path.suffix == ".svg":
        box = re.search(rb'viewBox="[-\d.]+ [-\d.]+ ([\d.]+) ([\d.]+)"', data)
        return round(float(box[1])), round(float(box[2]))
    chunk = data[12:16]
    if chunk == b"VP8 ":
        width, height = struct.unpack("<HH", data[26:30])
        return width & 0x3FFF, height & 0x3FFF
    if chunk == b"VP8L":
        bits = int.from_bytes(data[21:25], "little")
        return (bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1
    return int.from_bytes(data[24:27], "little") + 1, int.from_bytes(data[27:30], "little") + 1
