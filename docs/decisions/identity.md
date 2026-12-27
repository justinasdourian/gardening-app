# Identity design decisions

Brand name, voice, mark, palette and the look of the design system, plus how the dev build is told apart. Newest first. The engineering for the same brand is in [theme.md](theme.md). Design calls for screens are in [design.md](design.md). Other areas: [decisions index](README.md).

## 2026-12-25: iPhone icon and launch picture

- **The dark icon has no outer outline.** Ink disappears on Apple's dark background, so the body's red runs to the outline's edge. The calyx is a brighter green (`#7DB23F`) and fills its star. Rejected: keeping Ink, which loses the outline and stem, and a pale green edge, which looks like a sticker and is busy at small sizes.
- **The tinted icon has a white calyx on a gray body,** so the calyx takes the brightest tint. Rejected: Android's one-color silhouette, which gives up the difference between body and calyx, and a light body with a dark calyx, which hides the stem. An orange tint can still look like a pumpkin.
- **The tomato fills 72% of the icon's width,** a little more than Android's 69%, because the rounded square leaves more room than a circle.
- **The launch picture copies Android's splash exactly:** a 160 pt circle and the same pivot.

## 2026-12-23: No white highlight on the tomato

The mark and the tomato crop icon have no white highlight. Justin found the streak annoying and approved the drawing without it. Nothing else in either drawing changes, and other crops keep their highlights.

## 2026-12-23: New short form of the brand promise

The short form is now "Keep track of everything you grow." User feedback was that "Your garden, remembered." sounds like an obituary for the garden. Rejected: "See what grows best in your garden." (suggests the app works out the answer), "A notebook for your garden" (next to the name Heirloom, it suggests an old family notebook) and "Keep track of your garden." (any garden app could say it).

The long form in [voice.md](../voice.md) changes from "remembers your garden, so you don't have to" to "keeps track of your garden", to match and to drop a stock advertising phrase.

## 2026-12-21: "To do" and "Fertilize"

Justin chose both for harvest reminders.

- **The tab is "To do"**, the list of what is due and coming.
- **The reminder type is "Fertilize"**.

## 2026-12-19: "Planting" and "open ground", "sown" and "planted"

Planting areas replaced the grid of squares, so the words changed with it. Justin approved the strings in the [tech spec review](https://claude.ai/artifact/BKPteMohUC3ZTV3hKNxq1B).

- **"Planting", not "spot".** A planting is one crop in one patch of a bed, any size. Rejected: keeping "spot", which meant a one-foot square; "area", which reads as the bed.
- **"Sown" and "planted" name how a crop went in.** Sown means seed went straight into the bed. Planted means starts went in, with a count. "Plant" stays the everyday verb for both. This replaces the 2026-12-14 call that "plant" covers both, now that the app records the difference. Rejected: "sow" as a verb in buttons.
- **No helper lines in the close-up or the form.** The design source's instructional lines are not built.

## 2026-12-14: App voice and core user

Justin approved the [voice and copy review](https://claude.ai/artifact/KszfjAmF5CbJr5et5LaXTu) and the [core user persona](https://claude.ai/artifact/HZxCWKUt1sGyCjAtgRmtjW), written up in [voice.md](../voice.md) and [personas/](../personas/README.md).

- **"Garden" everywhere in the app, not "yard".** Rejected: garden for the whole and yard for the ground beds sit on, which made two words for one place. Revisit if the app covers the whole landscape.
- **"Spot", not "square".** Beds may stop being grids. Rejected: keeping "square" until the grid goes.
- **Personality only in empty states, the welcome and first-time hints**, and never as an inside nod. "At the seed rack, you'll know what you already have" was cut as too cute. Rejected: plain everywhere; light wit throughout.
- **"Plant", not "sow".** Rejected: sow for direct-seeded crops, which the app can't tell apart.
- **Personas live in `docs/personas/`**, and nothing outside that folder names one, so renaming or adding a persona touches one folder. Rejected: one `persona.md` named everywhere.
- **"My garden" stays** as the one first-person line, the name on a garden notebook's cover.
- **Verb tense matches the action's time**, and suggestions use "such as".

## 2026-12-11: Heirloom dev icon and label

The debug build shows as "Heirloom dev" with the same mark on a Sungold (`#F6A623`) background instead of the Green Zebra tint, so it can't be mistaken for the release app in the app drawer. The splash icon background follows. Rejected: a "DEV" banner on the icon, which needs a second set of icon assets to maintain.

## 2026-12-10: Heirloom name, brand and launch

Approved [brand package](https://claude.ai/artifact/D7LM9gfysZDMhzQPehWSum), source in [design/heirloom](../shipped/heirloom/design/FirstRun.dc.html), written up in [design-system.md](../design-system.md). The app is renamed from Garden Patch to Heirloom, which was picked from the naming shortlist for its fit with the heirloom-tomato look.

- **The mark is a ribbed heirloom tomato** (sketch A), on a Green Zebra tint icon, never on red.
- **The wordmark is lowercase Sacramento in Cherokee Purple,** outlined to vector. It appears only on brand surfaces: the splash, the welcome, the packet, store art and the README.
- **Gabarito tops out at 700.** Screen titles, the letter seal and History's year headings drop from 800, to match the lighter, hand-made feel of the brand.
- **Launch follows Android's splash rules:** an animated icon under a second and no branding image. The calyx pop is the brand moment on every launch.
- **A one-time welcome on first launch** writes the wordmark over the empty yard, which shows without its red header until the first bed is added.

Rejected along the way:

- **Brandywine as the name** (the research doc's pick) and Trowel, Furrow, Tilth and Seedling. Justin chose Heirloom.
- **Sketch B (slice) and C (calyx from above).** B read as a biology slide and C as something else entirely.
- **Yellowtail and the other scripts** for the wordmark. Sacramento was lighter and read as handwriting, not a logo font.
- **Script on the "My garden" header,** in white on red or as a packet label. Thin strokes shimmer on red, and a white header breaks "red means home".
- **A branding image under the splash icon.** Google advises against it.
- **Writing the wordmark on every launch.** It doubled the splash and slowed every open.

## 2026-12-06: Garden Patch name and Heirloom design system

Approved [design system](https://claude.ai/artifact/TQJUvtwttARkcTs1wuWzKS), written up in [design-system.md](../design-system.md), source in [design/visual-identity](../shipped/restyle/design/Foundations.dc.html). The app is named Garden Patch. The Heirloom look uses white paper, colors named for heirloom tomatoes (Roma header, Cherokee Purple actions, Brandywine and Green Zebra accents), Gabarito for all type in sentence case, and the calyx as the one ornament. Crops are drawn icons on the bed squares, with the first letter only as a fallback. This replaces the first-letter squares from the bed grid look. A planned crop is its icon as a dashed outline on bare soil, which replaces the dashed square border.

Rejected along the way:
- Seed Packet (cream, soft serif, clay) read as generic AI-made design.
- Chromolitho was closest, but its all-bold blocky letters were hard to read.
- Seed Crate and Market Sign missed.
- Vine-ripe (Schibsted Grotesk, vine green) was calmer, but Heirloom had more personality and more of a seed-packet feel.

Product direction: the identity must not depend on a grid of squares, which the app will move away from. The app may reach the Play Store and doubles as a portfolio piece. Dark mode comes later.
