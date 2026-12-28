"""Help, About, Privacy and the not-found page."""

import re

from layout import questions

HELP_GROUPS = [("app", "Getting the app"), ("data", "Your garden data"), ("using", "Using Heirloom")]


def help_page(site):
    words = site.words
    sections = []
    for anchor, heading in HELP_GROUPS:
        keys = words.group_keys("Help", heading)
        asked = [key[:-2] for key in keys if key.endswith(".q")]
        pairs = [(words.html(f"{k}.q"), _answer(words, k, keys), "install" if k == "help.install" else None)
                 for k in asked]
        sections.append((anchor, heading, questions(pairs)))
    sections.append(("contact", words.html("help.contact.h2"), _paragraphs([words.html("help.contact.body")])))
    return _text_page(site, "/help/", "help", [words.html("help.lead")], sections, "sprouts.svg", "art300")


def about(site):
    words = site.words
    link = words.html("about.code.link")
    repo = re.search(r"\(opens (https://[^)]+)\)", words.raw("about.code.link")) if link else None
    blocks = [
        ("why", [words.html("about.why.1"), words.html("about.why.2")]),
        ("code", [words.html("about.code.body"),
                  f'<a class="more" href="{repo[1]}">{link}</a>' if repo else ""]),
        ("sample", [words.html("about.sample.body")]),
        ("contact", [words.html("about.contact.body")]),
    ]
    sections = [(key, words.html(f"about.{key}.h2"), _paragraphs(parts)) for key, parts in blocks]
    return _text_page(site, "/about/", "about", [words.html("about.lead")], sections, "beds-s.svg", "art300")


def privacy(site):
    words = site.words
    sections = [
        (re.sub(r"[^a-z]+", "-", heading.lower()).strip("-"), heading, _paragraphs(blocks))
        for heading, blocks in words.privacy_sections()
    ]
    if site.analytics_id:
        # consent.js shows the button, which reopens the cookie banner.
        button = f'<button type="button" id="cookie-settings" class="more" hidden>{words.html("privacy.cookies.button")}</button>'
        sections = [(a, h, body + button if a == "how-to-manage-cookies" else body) for a, h, body in sections]
    lead = [words.html("privacy.updated"), words.html("privacy.lead")]
    return _text_page(site, "/privacy/", "privacy", lead, sections, "rack-s.svg", "art230")


def not_found(site):
    words = site.words
    body = f"""<main class="w missing">
<h1>{words.html("404.h1")}</h1>
<p class="lead">{words.html("404.body")}</p>
<a class="btn" href="/">{words.html("404.button")}</a>
</main>"""
    return site.page("/404.html", words.plain("404.title"), "", body)


def _text_page(site, path, key, lead, sections, art, art_class):
    words = site.words
    sections = [(anchor, heading, body) for anchor, heading, body in sections if heading and body]
    jump = "".join(f'<a href="#{anchor}">{heading}</a>' for anchor, heading, _ in sections)
    lead_html = "".join(f'<p class="lead">{line}</p>' for line in lead)
    content = "".join(f'<section id="{a}"><h2>{heading}</h2>{body}</section>' for a, heading, body in sections)
    body = f"""<div class="w title">
<div><h1>{words.html(f"{key}.h1")}</h1>{lead_html}</div>
{site.img(art, cls=f"desktop {art_class}", lazy=False)}
</div>
<div class="soil" aria-hidden="true"></div>
<main class="w help">
<nav class="jump" aria-label="On this page">{jump}</nav>
<div class="sections">{content}</div>
</main>"""
    return site.page(path, words.plain(f"{key}.title"), words.plain(f"{key}.desc"), body)


def _answer(words, key, keys):
    """A help answer: one paragraph (.a), several (.a1, .a2) or numbered steps (.1, .2 and an optional .note)."""
    steps = [k for k in keys if re.fullmatch(rf"{re.escape(key)}\.\d+", k)]
    if steps:
        items = "".join(f"<li><span>{words.html(k)}</span></li>" for k in steps if words.html(k))
        note = f"<p>{words.html(f'{key}.note')}</p>" if words.has(f"{key}.note") else ""
        return f'<div class="steps"><ol>{items}</ol>{note}</div>'
    answers = [k for k in keys if re.fullmatch(rf"{re.escape(key)}\.a\d*", k)]
    if not answers:
        raise SystemExit(f"copy.md has no answer for '{key}.q'")
    return _paragraphs([words.html(k) for k in answers])


def _paragraphs(blocks):
    out = []
    for block in blocks:
        if not block:
            continue
        if isinstance(block, list):
            out.append("<ul>" + "".join(f"<li>{item}</li>" for item in block) + "</ul>")
        elif block.startswith("<a "):
            out.append(block)
        else:
            out.append(f"<p>{block}</p>")
    return "".join(out)
