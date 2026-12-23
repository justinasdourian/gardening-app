# Website decisions

The website for Heirloom Garden Planner, in `site/`. Newest first. Each entry records what we decided and why. Other areas: [decisions index](README.md).

## 2026-12-23: A static site built by a small Python script

The pages are plain HTML and CSS with no JavaScript needed, no cookies and nothing loaded from other companies. `scripts/build-site.py` writes them to `build/site/` (gitignored); `--serve` shows them locally. Planned hosting is Cloudflare, with that script as the build step and `build/site` as the output folder. Nothing is set up there yet.

- **The words live in `site/copy.md`,** the copywriter's own file, keyed table rows. Replacing it changes the site without touching layout. A key with no text leaves its line, and an emptied section, off the page. The build fails if a key or alt text it needs is gone. Alternatives: hand-written HTML, rejected because shared parts repeat on ten pages and every copy round would mean editing markup; a site generator such as Eleventy or Hugo, rejected because it adds a toolchain for ten pages.
- **The domain is one value in `site/site.json`,** used by canonical links, the sitemap, `robots.txt`, share previews and the contact address. It stays `[domain]` until Justin picks one. Facts still missing show highlighted in yellow and must be filled before the site goes public.
- **Gabarito is served from the site,** as the app's four TTFs, not from Google Fonts. WOFF2 would be smaller and needs an extra tool to make.
- **Pictures are copied from the approved design** into `site/static/assets/`. Screenshots and the trailer still show the earlier tomato; replace those files under the same names.
- **The local server answers byte ranges and serves `404.html`,** because Python's own server can't, and browsers need ranges to seek the trailer.
