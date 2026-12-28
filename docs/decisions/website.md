# Website decisions

The website for Heirloom Garden Planner, in `site/`. Newest first. Each entry records what we decided and why. Other areas: [decisions index](README.md).

## 2026-12-28: www forwards to the bare domain

`site/www/` is a second, tiny Worker that redirects `www.heirloomgarden.app` to the same page on `heirloomgarden.app`. Alternatives: serve the site on both, rejected because Analytics only runs on the bare domain; redirect inside the site's Worker, rejected because every file would then pass through code and count against the free plan's daily limit.

## 2026-12-28: "View on GitHub" under every download button

The app installs from outside an app store, so each download button has a link to the source under it, to let a gardener see what they are installing. Alternative: link the release page, rejected because it shows files, not the code.

## 2026-12-28: Google Analytics, asking first where the law requires it

Justin chose Google Analytics 4 over Cloudflare Web Analytics, which sets no cookies, to follow a visitor's path and measure ads later. `site/static/consent.js` does all of it, and `analytics_id` in `site/site.json` turns it on: empty means no analytics or notice.

- **Everyone sees the same small banner,** with "Accept" and a "No thanks" link under it, fixed to the bottom (Justin).
- **In the EU, EEA, UK, Switzerland, Canada and their territories, nothing from Google loads until "Accept".** Elsewhere it loads on arrival and "No thanks" turns it off. Canada is in for Quebec, which a country code can't single out. An Accept-only banner was rejected because it isn't consent in the EU or UK.
- **The page reads the country from `/cdn-cgi/trace`,** which Cloudflare serves on every site it hosts, and asks if the lookup fails. `request.cf.country` in the Worker was rejected because every page would then run through it.
- **The privacy policy names Google Analytics once,** because its terms require it, and otherwise says "analytics provider" and "hosting company" (Justin).
- **Only the live domain loads the tag,** so previews and local builds send nothing.
- **Google Signals and ad personalization are off.** Cookies last 13 months, the choice 6. The policy says visitor-level data is kept 14 months, which is a setting in the Analytics account.

## 2026-12-28: Hosted as a Cloudflare Worker with static files

`site/wrangler.jsonc` publishes `build/site`. The `website.yml` workflow publishes a preview for a pull request that changes the site, and heirloomgarden.app when the site changes on `main`. The preview is a separate Worker on a `workers.dev` address, marked noindex, and `scripts/check-site.py` checks each publish. Alternatives: Cloudflare Pages, rejected because Cloudflare now puts new features into Workers; one Worker for both, rejected because a preview publish must never touch the public site.

- **`site/worker.js` answers byte ranges for the trailer,** because Cloudflare's static files don't, and Safari won't play a video without them.
- **Every file is sent with `no-transform`,** so Cloudflare can't rewrite the email address or add its analytics script. The dashboard settings stay off too.
- **Publishing to the domain fails while a fact is missing** (`build-site.py --release`), such as the privacy policy's date.

## 2026-12-28: Direct download under a fixed file name

"Download for Android" links to `releases/latest/download/heirloom.apk`, and `release.yml` attaches the app under that name beside the versioned one. Alternatives: link the release page, rejected because it asks the gardener to find the right file; put the version in the site, rejected because every release would need a site change. A release without `heirloom.apk` breaks the button.

The share picture and `apple-touch-icon.png` are PNGs in `site/static/assets/`, exported once from the design. The share picture reuses the Home heading and variety drawings, so export it again if either changes.

## 2026-12-23: A static site built by a small Python script

The pages are plain HTML and CSS with no JavaScript needed. The only thing loaded from another company is Google Analytics (above). `scripts/build-site.py` writes them to `build/site/` (gitignored); `--serve` shows them locally.

- **The words live in `site/copy.md`,** the copywriter's own file, keyed table rows. Replacing it changes the site without touching layout. A key with no text leaves its line, and an emptied section, off the page. The build fails if a key or alt text it needs is gone. Alternatives: hand-written HTML, rejected because shared parts repeat on ten pages and every copy round would mean editing markup; a site generator such as Eleventy or Hugo, rejected because it adds a toolchain for ten pages.
- **The domain is one value in `site/site.json`,** used by canonical links, the sitemap, `robots.txt`, share previews and the contact address. It is `heirloomgarden.app`, and the contact address is `support@` there. Facts still missing show highlighted in yellow and must be filled before the site goes public.
- **Gabarito is served from the site,** as the app's four TTFs, not from Google Fonts. WOFF2 would be smaller and needs an extra tool to make.
- **Pictures are copied from the approved design** into `site/static/assets/`. The screenshots have the new drawings added by hand and the trailer shows the old ones; replace those files under the same names before launch.
- **The local server answers byte ranges and serves `404.html`,** because Python's own server can't, and browsers need ranges to seek the trailer.
