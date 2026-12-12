# Design decisions

Newest first. The designer records each approved design call here, with what was rejected and why, so later designs build on it instead of reopening it. Brand identity and the look of the design system live in [identity.md](identity.md). Engineering decisions live in the other files in this folder, listed in the [index](README.md).

## 2026-12-12: Seed inventory

Justin accepted the [seed inventory design](../in-progress/seed-inventory/design/Main.dc.html) on 2026-12-12.

- **Tabs run Seeds, Garden, History**, the order a season runs; Garden still opens first. History's clock icon becomes a garden journal (book and leaf). Rejected: a harvest basket, since harvest isn't tracked yet.
- **One row per packet** under its crop heading, with variety, year and age, source, and the amount. Rejected: one row per variety with a packet count, which hides the year that tells you a packet is old.
- **Amount is a four-step picker** (Full, Some, Low, Empty) everywhere, shown as three Cedar seeds plus the word, with "about 15 left" when the seed count is known. Rejected: a slider or percent, since nobody knows it that precisely; signal bars.
- **Used-up packets leave the list**, with a line counting them; search still finds them, tagged "Used up".
- **Add packet floats at the bottom center** above the tabs and opens a full-screen form with Save and "Save and add another", which keeps year and source.
- **Rename:** a pencil on the crop sheet renames a crop. A variety changes in Edit packet, which asks "everywhere, or just this packet?" when others use the name. Rejected: a Rename button on every variety row.
- **Planting offers "From your seeds"** under Crop, then a skippable "How much is left?" sheet, once per packet per day, never for planned plantings. Rejected: asking inside the planting form, a second decision mid-planting.
- **Press and hold open ground adds a bed**: an outline you drag, steppers that resize it live, red with Add off on overlap. A one-time tip follows the first bed. The +/- zoom buttons go; Fit all beds stays for one-handed use and TalkBack.

## 2026-12-11: Bed name tags fit short names at the largest font

A tag grows past its bed's width to fit the whole name, up to 120 dp, then truncates with "...". It starts at its bed's left edge and grows right only, and stops 4 dp short of the next tag whose strip overlaps its own, so neighbor tags never overlap. A tag is never narrower than its bed, and the old 60 dp minimum is gone: it yields to a neighbor. If fewer than two letters fit, only the calyx is drawn (still tappable). The bed being edited (tray open, or being dragged) takes all the width it wants and draws on top; its neighbors fit around it, and keep their widths during a drag until drop. Widths depend on zoom and bed positions, never on pan, and touch handling uses the same widths. Before, a tag was at least 60 dp wide with 27 dp of calyx and padding, so at the largest font "Bed B" on a 2 ft bed read "Be..." and at the new zoom limit often "B..." or just "...". Rejected: shrinking the text, which breaks the user's font size; wrapping the name onto a second line, which doubles the strip's height over the neighbors; showing names only when selected, which leaves the map unlabelled.

## 2026-12-11: Zoom out past the beds

You can always zoom the yard map out to see at least 40 ft of yard across its narrower side (about 10 dp per foot on a phone held upright), or further if fitting every bed needs it. Fit all still frames the beds plus 1 ft. Before, the smallest zoom was fit all, so one bed locked the map close in with no room to drag (issue #42). An empty yard keeps its fixed zoom. The zoom-out button greys out at the limit. Rejected: a fixed dp-per-foot floor, because it would change with screen size and rotation; a larger 100 ft view, which makes one bed a speck.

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

## 2026-12-06: Planting history tab

Approved [design](https://claude.ai/artifact/GA67zhQtwR477yEXXagyja), source in [design/planting-history](../shipped/history/design/Main.dc.html). A bottom tab bar holds Garden and History, and hides while a bed is in edit mode. History lists plantings newest planted first under year headers, with search (crop and variety) above the list. A growing crop shows a "Growing" tag instead of an end date. A row opens full-screen details where only notes can change; clearing stays on the map (Justin: a Clear button in History details was rejected, since you rarely clear without seeing the bed). Notes use one full-screen editor with an explicit Save, reached from History details or a Notes card on the map's square sheet, and leaving with unsaved edits asks "Discard your changes?". Clear becomes a bottom sheet with the date and optional, prefilled notes; Cancel plan keeps its dialog with no notes. The square sheet's button stays "Edit", because it opens the planting form, not a save.

## 2026-12-06: Trays and copy polish

Approved [design](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6). One field label style everywhere. Dates read relative where the exact day doesn't matter ("3 days ago"). The planting tray is titled "What's planted here?". A planned crop is removed with "Cancel plan", which asks for no date. The bed tray summary reads "6 × 3 ft · 1 planted · 2 planned". Copy is short and prescriptive: "Beds can't overlap. Try a different location."

## 2026-12-05: Yard map

Approved [design](https://claude.ai/artifact/1pNL5NboT1FY8zqX7oVaDE), source in [design/yard-map](../shipped/multi-bed/design/Main.dc.html). One map is the home screen. Tapping a square opens the v1 sheets; zoomed out, a tap zooms to the bed. Press-and-hold a bed or tap its name tag to open the edit tray (drag to move, Rotate, Rename, Remove). No separate Arrange mode or bed screen: rejected as an extra step for something the map already shows. A bed dropped on another turns red and slides back, and a rotate into another bed is refused. Long names truncate with "...". New beds are named with the lowest free "Bed N".

## 2026-12-05: Bed grid look

Approved [mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM). Wood frame, soil-colored empty squares, a per-crop tint that is always on (a toggle was rejected), and a dashed outline for planned crops. A square shows its crop's first letter, or nothing when empty. Bottom sheets view, add and edit; a dialog confirms clearing, with the date defaulting to today. The info card shows crop, variety, count, planted date and days in the ground. No bed orientation marker in v1.
