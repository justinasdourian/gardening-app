# Design decisions

Newest first. The designer records each approved design call here, with what was rejected and why, so later designs build on it instead of reopening it. Engineering decisions live in the other files in this folder, listed in the [index](README.md).

## 2026-12-11: Bed name tags fit short names at the largest font

A tag grows past its bed's width to fit the whole name, up to 120 dp, then truncates with "...". It starts at its bed's left edge and grows right only, and stops 4 dp short of the next tag whose strip overlaps its own, so neighbor tags never overlap. A tag is never narrower than its bed, and the old 60 dp minimum is gone: it yields to a neighbor. If fewer than two letters fit, only the calyx is drawn (still tappable). The bed being edited (tray open, or being dragged) takes all the width it wants and draws on top; its neighbors fit around it, and keep their widths during a drag until drop. Widths depend on zoom and bed positions, never on pan, and touch handling uses the same widths. Before, a tag was at least 60 dp wide with 27 dp of calyx and padding, so at the largest font "Bed B" on a 2 ft bed read "Be..." and at the new zoom limit often "B..." or just "...". Rejected: shrinking the text, which breaks the user's font size; wrapping the name onto a second line, which doubles the strip's height over the neighbors; showing names only when selected, which leaves the map unlabelled.

## 2026-12-11: Zoom out past the beds

You can always zoom the yard map out to see at least 40 ft of yard across its narrower side (about 10 dp per foot on a phone held upright), or further if fitting every bed needs it. Fit all still frames the beds plus 1 ft. Before, the smallest zoom was fit all, so one bed locked the map close in with no room to drag (issue #42). An empty yard keeps its fixed zoom. The zoom-out button greys out at the limit. Rejected: a fixed dp-per-foot floor, because it would change with screen size and rotation; a larger 100 ft view, which makes one bed a speck.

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

## 2026-12-07: Restyle build calls

Designer calls made while signing off the Garden Patch restyle builds. They fill gaps the design system left open; none changes scope, so none needed Justin.

- **Planned crops are Ink only.** A planned icon is dashed Ink outlines with no fills, no colored stems and no highlights, as the design system says. The icon canvas kept colored strokes and highlights and is now fixed to match.
- **The Garden header keeps the full summary**, "2 beds · 20 planted · 18 planned", not the canvas's shorter "29 planted · 3 planned", because the bed count is useful and costs nothing. It sits beside the title when both fit and drops below it when they don't.
- **Add bed is a filled Cherokee Purple pill** with "+ Add bed". It's the Garden screen's main action. The canvases never drew it; the old Brandywine-tint button read as secondary.
- **Dialogs are Paper**, like sheets. Husk is for fields and search only.
- **The empty yard keeps "Start your yard".** The screen is titled "My garden", but the empty state is about starting the map, which the glossary calls the yard, and its body uses both words: "Add each bed in your garden, then drag it to where it sits in your yard."
- **Clearing takes 450 ms**: the crop lifts, then drifts to the History tab. The design gave no number. Sheets keep Material's own slide instead of a custom 280 ms, because changing it means replacing the theme's motion scheme for every component.
- **The planting sheet keeps the full date beside the relative day** ("Planted Nov 25, 2026", "12 days ago"), because the exact date is part of the record. It drops the canvas's "What's planted here?" line and bed name: the gardener just tapped that square.
- **The notes editor shows "Notes" once**, as its header title. The field's own label is hidden but still read by TalkBack.
- **Tall sheets stop below the status bar**, which keeps its white icons over the dimmed red header. A sheet that ran under it put white icons on white.
- **The bed tray's actions drop below its text only when large text leaves no room.** At normal sizes they sit beside the name and summary, and the summary is never cut off.
- **The toast stays clear of the controls**: left of the zoom buttons on the map, and above the bed tray in edit mode.
- **Captions wrap rather than cut off**, such as the Add bed size line "4 × 8 ft · 32 squares".

## 2026-12-06: Notes save themselves

Justin: notes should always be saved when the field is left. This replaces the explicit Save and the "Discard your changes?" question below. The notes editor saves on Save, close, back and leaving the app. The clear sheet saves its notes even when the square isn't cleared.

## 2026-12-06: Garden Patch name and Heirloom design system

Approved [design system](https://claude.ai/artifact/TQJUvtwttARkcTs1wuWzKS), written up in [design-system.md](../design-system.md), source in [design/visual-identity](../shipped/restyle/design/Foundations.dc.html). The app is named Garden Patch. The Heirloom look uses white paper, colors named for heirloom tomatoes (Roma header, Cherokee Purple actions, Brandywine and Green Zebra accents), Gabarito for all type in sentence case, and the calyx as the one ornament. Crops are drawn icons on the bed squares, with the first letter only as a fallback. This replaces the first-letter squares from the bed grid look. A planned crop is its icon as a dashed outline on bare soil, which replaces the dashed square border.

Rejected along the way:
- Seed Packet (cream, soft serif, clay) read as generic AI-made design.
- Chromolitho was closest, but its all-bold blocky letters were hard to read.
- Seed Crate and Market Sign missed.
- Vine-ripe (Schibsted Grotesk, vine green) was calmer, but Heirloom had more personality and more of a seed-packet feel.

Product direction: the identity must not depend on a grid of squares, which the app will move away from. The app may reach the Play Store and doubles as a portfolio piece. Dark mode comes later.

## 2026-12-06: Planting history tab

Approved [design](https://claude.ai/artifact/GA67zhQtwR477yEXXagyja), source in [design/planting-history](../shipped/history/design/Main.dc.html). A bottom tab bar holds Garden and History, and hides while a bed is in edit mode. History lists plantings newest planted first under year headers, with search (crop and variety) above the list. A growing crop shows a "Growing" tag instead of an end date. A row opens full-screen details where only notes can change; clearing stays on the map (Justin: a Clear button in History details was rejected, since you rarely clear without seeing the bed). Notes use one full-screen editor with an explicit Save, reached from History details or a Notes card on the map's square sheet, and leaving with unsaved edits asks "Discard your changes?". Clear becomes a bottom sheet with the date and optional, prefilled notes; Cancel plan keeps its dialog with no notes. The square sheet's button stays "Edit", because it opens the planting form, not a save.

## 2026-12-06: Trays and copy polish

Approved [design](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6). One field label style everywhere. Dates read relative where the exact day doesn't matter ("3 days ago"). The planting tray is titled "What's planted here?". A planned crop is removed with "Cancel plan", which asks for no date. The bed tray summary reads "6 × 3 ft · 1 planted · 2 planned". Copy is short and prescriptive: "Beds can't overlap. Try a different location."

## 2026-12-05: Yard map

Approved [design](https://claude.ai/artifact/1pNL5NboT1FY8zqX7oVaDE), source in [design/yard-map](../shipped/multi-bed/design/Main.dc.html). One map is the home screen. Tapping a square opens the v1 sheets; zoomed out, a tap zooms to the bed. Press-and-hold a bed or tap its name tag to open the edit tray (drag to move, Rotate, Rename, Remove). No separate Arrange mode or bed screen: rejected as an extra step for something the map already shows. A bed dropped on another turns red and slides back, and a rotate into another bed is refused. Long names truncate with "...". New beds are named with the lowest free "Bed N".

## 2026-12-05: Bed grid look

Approved [mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM). Wood frame, soil-colored empty squares, a per-crop tint that is always on (a toggle was rejected), and a dashed outline for planned crops. A square shows its crop's first letter, or nothing when empty. Bottom sheets view, add and edit; a dialog confirms clearing, with the date defaulting to today. The info card shows crop, variety, count, planted date and days in the ground. No bed orientation marker in v1.
