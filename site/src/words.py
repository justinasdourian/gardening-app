"""Reads the site's words from copy.md, so copy changes never touch layout.

copy.md holds `| key | text |` tables, `| Image | Text |` alt-text tables and the privacy policy as prose.
A row with no text is a line cut from the page. In the text, [[label]] and [[label → target]] are links and [square brackets] mark a missing fact.
"""

import html
import re

# release.yml attaches the app under this name, so the address works for every version.
DOWNLOAD_URL = "https://github.com/justinasdourian/gardening-app/releases/latest/download/heirloom.apk"
# The source, offered beside the download so a gardener can see what they are installing.
REPO_URL = "https://github.com/justinasdourian/gardening-app"
# Link targets copy.md may name in plain words. The main button's label also works, and means the app download.
PAGE_TARGETS = {"Help, install": "/help/#install"}

_LINK = re.compile(r"\[\[((?:[^\[\]→])+?)(?: → (https://[^\]]+|\[[^\]]+\]|[^\[\]]+))?\]\]")
_PLACEHOLDER = re.compile(r"\[([^\[\]]+)\]")


class Words:
    def __init__(self, markdown, domain):
        self.domain = domain
        markdown = markdown.split("## Words to change")[0].replace("[domain]", domain)
        self._sections = dict(re.findall(r"^## (.+?)\n(.*?)(?=^## |\Z)", markdown, re.S | re.M))
        self._text = {}
        self._alt = {}
        for name, body in self._sections.items():
            keys, _, alts = body.partition("**Alt text**")
            for key, text in _rows(keys):
                self._text[key.split(" (")[0]] = text
            self._alt[name] = dict(_rows(alts))

    def raw(self, key):
        if key not in self._text:
            raise SystemExit(f"copy.md has no row for '{key}'")
        return self._text[key]

    def has(self, key):
        return key in self._text

    def plain(self, key):
        """For attributes and titles: no markup, without a trailing note such as '(links to Help)'."""
        text = re.sub(r" \((?:links to|opens) [^)]*\)$", "", self.raw(key))
        return html.escape(_LINK.sub(r"\1", text))

    def html(self, key):
        return self.inline(re.sub(r" \((?:links to|opens) [^)]*\)$", "", self.raw(key)))

    def alt(self, section, image):
        if image not in self._alt.get(section, {}):
            raise SystemExit(f"copy.md has no alt text for '{image}' under {section}")
        return html.escape(self._alt[section][image])

    def group_keys(self, section, heading):
        """Keys of the table under one ### heading, in order."""
        found = re.search(rf"^### {re.escape(heading)}\n(.*?)(?=^### |\Z)", self._sections[section], re.S | re.M)
        if not found:
            raise SystemExit(f"copy.md has no '### {heading}' under {section}")
        return [key.split(" (")[0] for key, _ in _rows(found[1])]

    def privacy_sections(self):
        """(heading, blocks) pairs from the policy's prose. A block is a paragraph or a list of items."""
        body = self._sections["Privacy"]
        start = body.index("**Information in the app**")
        parts = re.split(r"^\*\*([^*]+)\*\*$", body[start:], flags=re.M)[1:]
        sections = []
        for heading, text in zip(parts[::2], parts[1::2]):
            blocks = []
            for block in text.strip().split("\n\n"):
                if block.startswith("- "):
                    blocks.append([self.inline(line[2:]) for line in block.split("\n")])
                else:
                    blocks.append(self.inline(block))
            sections.append((html.escape(heading), blocks))
        return sections

    def inline(self, text):
        text = html.escape(text, quote=False)
        links = []

        def keep(match):
            label, target = match[1], match[2] or match[1]
            if target.startswith("["):
                return f"{label} {target}"
            if target == self._text.get("cta"):
                href = DOWNLOAD_URL
            else:
                href = target if target.startswith("https://") else PAGE_TARGETS.get(target)
            if not href:
                raise SystemExit(f"copy.md links to '{target}', which the site doesn't know")
            links.append(f'<a href="{href}">{label}</a>')
            return f"\x00{len(links) - 1}\x00"

        text = _LINK.sub(keep, text)
        text = _PLACEHOLDER.sub(r'<mark>[\1]</mark>', text)
        email = re.escape(f"support@{self.domain}")
        text = re.sub(email, lambda m: f'<a href="mailto:{m[0]}">{m[0]}</a>', text)
        text = re.sub(r"\*\*(.*?)\*\*", r"<strong>\1</strong>", text)
        return re.sub(r"\x00(\d+)\x00", lambda m: links[int(m[1])], text)


def _rows(markdown):
    rows = re.findall(r"^\| ([^|\n]+?) \|(.*)\|$", markdown, re.M)
    return [(key, text.strip()) for key, text in rows if key not in ("Key", "Image", "Where")]
