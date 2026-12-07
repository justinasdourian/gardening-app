# Design decisions

Newest first. The designer records each approved design call here, with what was rejected and why, so later designs build on it instead of reopening it. Engineering decisions live in [decisions.md](decisions.md).

## 2026-12-06: Notes save themselves

Justin: notes should always be saved when the field is left. This replaces the explicit Save and the "Discard your changes?" question below. The notes editor saves on Save, close, back and leaving the app. The clear sheet saves its notes even when the square isn't cleared.

## 2026-12-06: Garden Patch name and Heirloom design system

Approved [design system](https://claude.ai/artifact/TQJUvtwttARkcTs1wuWzKS), written up in [design-system.md](design-system.md), source in [design/visual-identity](design/visual-identity/Foundations.dc.html). The app is named Garden Patch. The Heirloom look uses white paper, colors named for heirloom tomatoes (Roma header, Cherokee Purple actions, Brandywine and Green Zebra accents), Gabarito for all type in sentence case, and the calyx as the one ornament. Crops are drawn icons on the bed squares, with the first letter only as a fallback. This replaces the first-letter squares from the bed grid look. A planned crop is its icon as a dashed outline on bare soil, which replaces the dashed square border.

Rejected along the way:
- Seed Packet (cream, soft serif, clay) read as generic AI-made design.
- Chromolitho was closest, but its all-bold blocky letters were hard to read.
- Seed Crate and Market Sign missed.
- Vine-ripe (Schibsted Grotesk, vine green) was calmer, but Heirloom had more personality and more of a seed-packet feel.

Product direction: the identity must not depend on a grid of squares, which the app will move away from. The app may reach the Play Store and doubles as a portfolio piece. Dark mode comes later.

## 2026-12-06: Planting history tab

Approved [design](https://claude.ai/artifact/GA67zhQtwR477yEXXagyja), source in [design/planting-history](design/planting-history/Main.dc.html). A bottom tab bar holds Garden and History, and hides while a bed is in edit mode. History lists plantings newest planted first under year headers, with search (crop and variety) above the list. A growing crop shows a "Growing" tag instead of an end date. A row opens full-screen details where only notes can change; clearing stays on the map (Justin: a Clear button in History details was rejected, since you rarely clear without seeing the bed). Notes use one full-screen editor with an explicit Save, reached from History details or a Notes card on the map's square sheet, and leaving with unsaved edits asks "Discard your changes?". Clear becomes a bottom sheet with the date and optional, prefilled notes; Cancel plan keeps its dialog with no notes. The square sheet's button stays "Edit", because it opens the planting form, not a save.

## 2026-12-06: Trays and copy polish

Approved [design](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6). One field label style everywhere. Dates read relative where the exact day doesn't matter ("3 days ago"). The planting tray is titled "What's planted here?". A planned crop is removed with "Cancel plan", which asks for no date. The bed tray summary reads "6 × 3 ft · 1 planted · 2 planned". Copy is short and prescriptive: "Beds can't overlap. Try a different location."

## 2026-12-05: Yard map

Approved [design](https://claude.ai/artifact/1pNL5NboT1FY8zqX7oVaDE), source in [design/yard-map](design/yard-map/Main.dc.html). One map is the home screen. Tapping a square opens the v1 sheets; zoomed out, a tap zooms to the bed. Press-and-hold a bed or tap its name tag to open the edit tray (drag to move, Rotate, Rename, Remove). No separate Arrange mode or bed screen: rejected as an extra step for something the map already shows. A bed dropped on another turns red and slides back, and a rotate into another bed is refused. Long names truncate with "...". New beds are named with the lowest free "Bed N".

## 2026-12-05: Bed grid look

Approved [mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM). Wood frame, soil-colored empty squares, a per-crop tint that is always on (a toggle was rejected), and a dashed outline for planned crops. A square shows its crop's first letter, or nothing when empty. Bottom sheets view, add and edit; a dialog confirms clearing, with the date defaulting to today. The info card shows crop, variety, count, planted date and days in the ground. No bed orientation marker in v1.
