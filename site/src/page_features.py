"""The four feature pages, which share one template, and the AI assistance page."""

from layout import next_link, questions

# copy section prefix -> (path, alt-text section, tint, hero art, hero screen, its alt row,
#                         (copy part, picture, alt row, width) in page order, next)
FEATURES = {
    "map": ("/garden-map/", "Garden map", "tint-map", "beds.svg", "garden.webp", "garden (top)",
            [("a", "c-size.webp", "new-planting", "w340"), ("d", "peppers.svg", "peppers (drawing)", "w480"),
             ("b", "c-move.webp", "move-planting", "w340"), ("c", "planned.svg", "planned pea (drawing)", "w412")],
            "/seeds/"),
    "seeds": ("/seeds/", "Seeds", "tint-seeds", "rack.svg", "seeds.webp", "seeds (top)",
              [("a", "c-scan.webp", "packet scan crop", "w360"), ("b", "twins.svg", "two packets (drawing)", "w400"),
               ("c", "c-form.webp", "planting form crop", "w380")], "/reminders/"),
    "reminders": ("/reminders/", "Reminders", "tint-reminders", "tasks.svg", "todo.webp", "todo (top)",
                  [("a", "c-timing.webp", "reminder", "w280"), ("b", "c-notif.webp", "notification", "w440"),
                   ("c", "c-cal.webp", "calendar", "w340")], "/harvests/"),
    "harvests": ("/harvests/", "Harvests", "tint-harvests", "basket.svg", "history.webp", "history (top)",
                 [("a", "c-log.webp", "log-harvest", "w340"), ("d", "baskets.svg", "baskets (drawing)", "w540"),
                  ("b", "c-hist.webp", "harvest-history", "w340"), ("c", "c-search.webp", "history-search", "w440")],
                 "/help/#install"),
}


def feature(site, key):
    path, section, tint, art, hero, hero_alt, pictures, next_path = FEATURES[key]
    words = site.words
    kept = [picture for picture in pictures if _has_section(words, key, picture[0])]
    rows = "".join(_row(site, key, section, tint, picture, i % 2 == 0) for i, picture in enumerate(kept))
    body = f"""<div class="band {tint}"><div class="w hero">
<div class="intro">
<h1>{words.html(f"{key}.h1")}</h1>
<p class="lead">{words.html(f"{key}.lead")}</p>
<div class="actions">{site.cta()}</div>
<div class="desktop scene">{site.img(art, lazy=False)}</div>
</div>
<div class="shot"><div class="clip"><div class="phone">{site.img(hero, words.alt(section, hero_alt), lazy=False)}</div></div></div>
</div></div>
<div class="soil" aria-hidden="true"></div>
<main>
<div class="w stack first-block">
{rows}
{_faq(site, key)}
</div>
{next_link(words.html(f"{key}.next"), next_path)}
</main>"""
    return path, site.page(path, words.plain(f"{key}.title"), words.plain(f"{key}.desc"), body)


def assistance(site):
    """Timing suggestions. There are no app screens of it yet, so the hero has a drawing."""
    words = site.words
    columns = "".join(
        f'<section class="words"><h2>{words.html(f"ai.{x}.h2")}</h2><p>{words.html(f"ai.{x}.body")}</p></section>'
        for x in "abc" if _has_section(words, "ai", x)
    )
    body = f"""<div class="band tint-ai"><div class="w soon">
<h1>{words.html("ai.h1")}</h1>
<p class="lead">{words.html("ai.lead")}</p>
<a class="btn full" href="/reminders/">{words.html("ai.cta")}</a>
<div class="art"><div class="desktop">{site.img("seedlings.svg", words.html("ai.tag"), lazy=False)}</div><div class="phone-only">{site.img("seedlings-s.svg", words.html("ai.tag"))}</div></div>
</div></div>
<div class="soil" aria-hidden="true"></div>
<main>
<div class="w stack first-block roomy">
<div class="three">{columns}</div>
{_faq(site, "ai")}
</div>
{next_link(words.html("ai.next"), "/help/#install")}
</main>"""
    return site.page("/ai-assistance/", words.plain("ai.title"), words.plain("ai.desc"), body)


def _has_section(words, key, part):
    return bool(words.html(f"{key}.{part}.h2") or words.html(f"{key}.{part}.body"))


def _row(site, key, section, tint, picture, flip):
    part, name, alt_row, width = picture
    words = site.words
    cls = f"screen {width}" if name.endswith(".webp") else width
    art = f'<div class="panel {tint}">{site.img(name, words.alt(section, alt_row), cls=cls)}</div>'
    text = f'<div class="words"><h2>{words.html(f"{key}.{part}.h2")}</h2><p class="lead">{words.html(f"{key}.{part}.body")}</p></div>'
    # The picture comes first on a phone whichever side it takes on a wide screen.
    return f'<section class="two{" flip" if flip else ""}">{art}{text}</section>'


def _faq(site, key):
    words = site.words
    faq = questions(
        (words.html(f"{key}.faq.{i}.q"), f"<p>{words.html(f'{key}.faq.{i}.a')}</p>", None) for i in (1, 2, 3)
    )
    if not faq:
        return ""
    return f'<section class="who"><h2>{words.html(f"{key}.faq.h2")}</h2><div>{faq}</div></section>'
