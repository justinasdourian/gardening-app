# Website decisions

The website for Heirloom Garden Planner, in `site/`. Newest first. Each entry records what we decided and why. Other areas: [decisions index](README.md).

## 2026-12-28: Google Analytics, behind a consent banner

Justin chose Google Analytics 4 over Cloudflare Web Analytics, which sets no cookies and needs no banner, to follow a visitor's path and measure ads later. `site/static/consent.js` does all of it, and `analytics_id` in `site/site.json` turns it on: empty means no analytics, banner or settings link.

- **Nothing from Google loads until consent** where we ask (Google's "basic" consent mode). The alternative, loading the tag with consent denied so it sends cookieless pings, is rejected because it contacts Google before the visitor answers.
- **The page reads the country from `/cdn-cgi/trace`,** which Cloudflare serves on every site it hosts. It asks in the EU, EEA, UK, Switzerland, Canada (Quebec needs consent and a country code can't single it out), their territories, and when the lookup fails. Alternatives: `request.cf.country` in the Worker, rejected because every page would then run through the Worker; asking everyone, rejected because most visitors don't need to be asked.
- **The banner sits above the header,** not fixed to the bottom, so it never covers the download button.
- **Only the live domain loads the tag,** so previews and local builds show the banner and send nothing.
- **Google Signals and ad personalization are off.** Cookies last 13 months, the choice 6. The privacy policy also says visitor-level data is kept 14 months, which is a setting in the Analytics account.

## 2026-12-28: Direct download under a fixed file name

"Download for Android" links to `releases/latest/download/heirloom.apk`, and `release.yml` attaches the app under that name beside the versioned one. Alternatives: link the release page, rejected because it asks the gardener to find the right file; put the version in the site, rejected because every release would need a site change. A release without `heirloom.apk` breaks the button.

The share picture and `apple-touch-icon.png` are PNGs in `site/static/assets/`, exported once from the design. The share picture reuses the Home heading and variety drawings, so export it again if either changes.

## 2026-12-23: A static site built by a small Python script

The pages are plain HTML and CSS with no JavaScript needed. The only thing loaded from another company is Google Analytics (above). `scripts/build-site.py` writes them to `build/site/` (gitignored); `--serve` shows them locally. Planned hosting is Cloudflare, with that script as the build step and `build/site` as the output folder. Nothing is set up there yet.

- **The words live in `site/copy.md`,** the copywriter's own file, keyed table rows. Replacing it changes the site without touching layout. A key with no text leaves its line, and an emptied section, off the page. The build fails if a key or alt text it needs is gone. Alternatives: hand-written HTML, rejected because shared parts repeat on ten pages and every copy round would mean editing markup; a site generator such as Eleventy or Hugo, rejected because it adds a toolchain for ten pages.
- **The domain is one value in `site/site.json`,** used by canonical links, the sitemap, `robots.txt`, share previews and the contact address. It is `heirloomgarden.app`, and the contact address is `support@` there. Facts still missing show highlighted in yellow and must be filled before the site goes public.
- **Gabarito is served from the site,** as the app's four TTFs, not from Google Fonts. WOFF2 would be smaller and needs an extra tool to make.
- **Pictures are copied from the approved design** into `site/static/assets/`. The screenshots have the new drawings added by hand and the trailer shows the old ones; replace those files under the same names before launch.
- **The local server answers byte ranges and serves `404.html`,** because Python's own server can't, and browsers need ranges to seek the trailer.
