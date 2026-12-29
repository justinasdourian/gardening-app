"""The home page."""

import json

from layout import questions

# (copy section, page, picture, its alt text's (section, row), extra classes)
PLOTS = [
    ("map", "/garden-map/", "c-map.webp", ("Home", "map crop"), "p7 tint-map tuck"),
    ("seeds", "/seeds/", "c-seeds2.webp", ("Seeds", "seeds (top)"), "p5 tint-seeds"),
    ("reminders", "/reminders/", "c-todo2.webp", ("Home", "to do crop"), "p5 tint-reminders"),
    ("harvests", "/harvests/", "c-search.webp", ("Home", "history search crop"), "p7 tint-harvests wide"),
]


def home(site):
    words = site.words
    plots = "".join(_plot(site, *plot) for plot in PLOTS)
    body = f"""<div class="w hero home-hero">
<div class="intro">
<h1>{words.html("home.h1")}</h1>
<p class="lead">{words.html("home.lead")}</p>
<div class="actions">{site.cta()}<a class="btn outline full" href="#trailer">{words.html("home.cta2")}</a></div>
<p class="ios">{words.html("home.ios")}</p>
<p class="facts">{words.html("home.facts")}</p>
<div class="desktop row-art">{site.img("row.svg", lazy=False)}</div>
</div>
<div class="shot">
<div class="clip"><div class="phone">{site.img("garden.webp", words.alt("Home", "garden (top)"), lazy=False)}</div></div>
<div class="phone-only row-small">{site.img("row-s.svg")}</div>
</div>
</div>
<div class="soil tall" aria-hidden="true"></div>
<main>
<div class="w first-block"><div class="bed">{plots}</div></div>
{_varieties(site)}
{_trailer(site)}
{_assistance(site)}
{_questions(site)}
</main>"""
    return site.page("/", words.plain("home.title"), words.plain("home.desc"), body, _structured_data(site))


def _plot(site, key, href, picture, alt, classes):
    words = site.words
    heading, text = words.html(f"home.{key}.h2"), words.html(f"home.{key}.body")
    if not heading and not text:
        return ""
    return f"""<section class="plot {classes}">
<div class="words"><h2>{heading}</h2><p>{text}</p><a class="more" href="{href}">{words.html(f"home.{key}.link")}</a></div>
{site.img(picture, words.alt(*alt), cls="screen")}
</section>"""


def _varieties(site):
    words = site.words
    heading, text = words.html("home.varieties.h2"), words.html("home.varieties.body")
    if not heading and not text:
        return ""
    alt = words.alt("Home", "varieties (drawing)")
    return f"""<section class="varieties">
<div class="w"><h2>{heading}</h2><p class="lead">{text}</p>
<div class="row desktop">{site.img("varieties.svg", alt)}</div>
<div class="row phone-only">{site.img("varieties-s.svg", alt)}</div>
</div>
<div class="soil" aria-hidden="true"></div>
</section>"""


def _assistance(site):
    words = site.words
    heading, text = words.html("home.ai.h2"), words.html("home.ai.body")
    if not heading and not text:
        return ""
    return f"""<div class="w ai"><section class="tint-ai">
<div class="words"><h2>{heading}</h2><p>{text}</p><a class="more" href="/ai-assistance/">{words.html("home.ai.link")}</a></div>
<div class="art">{site.img("seedlings-s.svg", words.html("ai.tag"))}</div>
</section><div class="soil" aria-hidden="true"></div></div>"""


def _trailer(site):
    """With a line of text it sits beside the video. Without one, the two are stacked and centered."""
    words = site.words
    text = words.html("home.trailer.body")
    layout = "two" if text else "centered"
    return f"""<section id="trailer" class="w trailer {layout}">
<div class="words"><h2>{words.html("home.trailer.h2")}</h2><p class="lead">{text}</p></div>
<div class="art"><video controls preload="none" playsinline width="720" height="1280" poster="/assets/poster.webp" aria-label="{words.alt("Home", "trailer (screen-reader label)")}"><source src="/assets/trailer.mp4" type="video/mp4"></video></div>
</section>"""


def _questions(site):
    """Beside "who it's for". Without that section, the questions' own heading takes its column."""
    words = site.words
    faq = questions((words.html(f"home.faq.{i}.q"), f"<p>{words.html(f'home.faq.{i}.a')}</p>", None) for i in (1, 2, 3))
    link = f'<a class="more" href="/help/">{words.html("home.faq.link")}</a>'
    heading = f'<h2>{words.html("home.faq.h2")}</h2>'
    who, who_text = words.html("home.who.h2"), words.html("home.who.body")
    if who or who_text:
        left = f'<section><h2>{who}</h2><p class="lead">{who_text}</p></section>'
    else:
        left, heading = heading, ""
    if not faq:
        heading = left = ""
    return f'<div class="w who">{left}<section class="faq">{heading}<div>{faq}</div>{link}</section></div>'


def _structured_data(site):
    """Tells search engines the site's and the app's names, platform and price."""
    name = "Heirloom Garden Planner"
    data = [
        {"@context": "https://schema.org", "@type": "WebSite", "name": name, "alternateName": "Heirloom",
         "url": site.origin + "/"},
        {"@context": "https://schema.org", "@type": "MobileApplication", "name": name, "alternateName": "Heirloom",
         "operatingSystem": "Android", "applicationCategory": "LifestyleApplication",
         "offers": {"@type": "Offer", "price": "0", "priceCurrency": "USD"}},
    ]
    return f'\n<script type="application/ld+json">{json.dumps(data)}</script>'
