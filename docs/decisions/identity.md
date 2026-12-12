# Identity design decisions

Brand name, mark, palette and the look of the design system, plus how the dev build is told apart. Newest first. The engineering for the same brand is in [theme.md](theme.md). Design calls for screens are in [design.md](design.md). Other areas: [decisions index](README.md).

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
