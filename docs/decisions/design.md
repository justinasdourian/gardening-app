# Design decisions

Newest first. The designer records each approved design call here, with what was rejected and why, so later designs build on it instead of reopening it. This file holds the seed features' calls; calls for the garden map, screens and restyle live in [design-garden.md](design-garden.md). Brand identity and the look of the design system live in [identity.md](identity.md). Engineering decisions live in the other files in this folder, listed in the [index](README.md).

## 2026-12-14: Seed packet scanning

Justin approved the [seed packet scanning design](../in-progress/seed-scanning/design/Main.dc.html) on 2026-12-14.

- **"Scan a packet" is the main way in**: a pill with scan-frame corners around the Seeds tab's packet, with a round outlined + beside it for typing. An empty Seeds tab offers "Scan your first packet" and "Type it in". Rejected: an AI sparkle (names the tech, not the action; overpromises on a form she must check; untrue without an AI model), a barcode icon (collides with the backlog barcode feature), a plain camera (reads as attaching a photo).
- **In-app camera, front then back** ("1 of 2"). The back is required, since it carries the year and growing info. Tap either thumbnail to retake that side. Camera permission is asked once, on the first scan.
- **The scan fills the Add packet form** after "Reading the packet...", with a photo strip, "Filled in from your photos. Check the details, then save." and Scan again. No per-field confidence marks. A partial read leaves fields blank and names what's missing in one line; it never guesses. An untouched scanned form closes without a discard prompt.
- **Duplicate hint** under Variety: one match shows its year ("You already have a 2024 Cherokee Purple packet."); two or more show a count and open a list, newest first. The whole hint is the tap target, with a chevron; its TalkBack label ends "See packet." Rejected: an "Open it" button, which read as opening the paper packet and wrapped a line.
- **Growing info** on the packet: Days to maturity, Days to sprout, Planting depth, Spacing; ranges allowed. Rejected: Sun and row spacing, which few packets print consistently.
- **Edit packet gets "Scan to fill in"**, which fills only blank fields, says "Filled in N blank fields" and tags each with Added.
- **Plantings show the packet's ready date**: "Ready around Aug 8" with "in 12 days", or a range ("Ready Aug 8 – Sep 7"). Past the date it reads "Packet estimate: ready around Aug 8", with no overdue state. Planned: "Ready around Sep 2, if planted Jun 14". Never "ready to harvest".
- **Packet sheet and Seeds list show the year only**; "N years old" goes, to stop lines wrapping. The packet sheet's amount becomes a read-only pill, first in its facts row; change it in Edit packet.

## 2026-12-12: Seed inventory

Justin accepted the [seed inventory design](../shipped/seed-inventory/design/Main.dc.html) on 2026-12-12.

- **Tabs run Seeds, Garden, History**, the order a season runs; Garden still opens first. History's clock icon becomes a garden journal (book and leaf). Rejected: a harvest basket, since harvest isn't tracked yet.
- **One row per packet** under its crop heading, with variety, year and age, source, and the amount. Rejected: one row per variety with a packet count, which hides the year that tells you a packet is old.
- **Amount is a four-step picker** (Full, Some, Low, Empty) everywhere, shown as three Cedar seeds plus the word, with "about 15 left" when the seed count is known. Rejected: a slider or percent, since nobody knows it that precisely; signal bars.
- **Used-up packets leave the list**, with a line counting them; search still finds them, tagged "Used up".
- **Add packet floats at the bottom center** above the tabs and opens a full-screen form with Save and "Save and add another", which keeps year and source.
- **Rename:** a pencil on the crop sheet renames a crop. A variety changes in Edit packet, which asks "everywhere, or just this packet?" when others use the name. Rejected: a Rename button on every variety row.
- **Planting offers "From your seeds"** under Crop, then a skippable "How much is left?" sheet, once per packet per day, never for planned plantings. Rejected: asking inside the planting form, a second decision mid-planting.
- **Press and hold open ground adds a bed**: an outline you drag, steppers that resize it live, red with Add off on overlap. A one-time tip follows the first bed. The +/- zoom buttons go; Fit all beds stays for one-handed use and TalkBack.
