# Design decisions

Newest first. The designer records each approved design call here, with what was rejected and why, so later designs build on it instead of reopening it. This file holds the calls since planting areas; the seed inventory and packet scanning calls are in [design-seeds.md](design-seeds.md); calls for the garden map, screens and restyle live in [design-garden.md](design-garden.md). Brand identity and the look of the design system live in [identity.md](identity.md). Engineering decisions live in the other files in this folder, listed in the [index](README.md).

## 2026-12-29: Settings pages, and a warning that stands out

Justin approved both in the [design](https://claude.ai/artifact/EcUS1r6dvtw3F6NDRTuo9o). In Settings, Timing suggestions and Animations are rows that each open their own page, not sections of the first page. Everywhere in the app, "You can't undo this." is bold and red, not underlined. Rejected: keeping the warning in the body's own style, where it is easy to read past.

## 2026-12-29: Dates are on neutral pills

Justin: red pills on a planting's dates make it look like something is wrong. The planted date and "days ago" pills are Husk with Ink text, like the plant count. Green stays for Growing and Harvesting, and a plan keeps its dashed outline. Rejected: green date pills, which would blur into the state pill beside them.

## 2026-12-29: No button in a row gets extra weight

Justin: a Done with a fill, and then one with a strong outline, read as already selected beside Edit and Delete. In a row of similar buttons none gets extra weight. In an open To do line the buttons are identical white tiles in the original size and layout, and only the icon and label are colored: green for Done, Planted and Start harvest, Ink for Edit, red for Delete and Cancel plan. This replaces the rule that Delete isn't red until the confirmation. A group line's "Mark 2 done" is the same white with a green label. Rejected: a fill, a heavier outline, bolder text, and a full-width filled pill.

## 2026-12-28: What gives way at large text

From the designer's iPhone review. A short Add a bed card drops its title, then its note, so the sizes show whole. From 1.5x text the planting card keeps Done and Planted under the part that scrolls, and the planting date goes under Plants. A title whose longest word doesn't fit is set smaller rather than broken. Rejected: scrolling to the sizes, and buttons that scroll away with the text.

## 2026-12-28: Several gardens and account screens

Approved by Justin. The calls are in [accounts.md](accounts.md).

## 2026-12-28: Crop timing suggestions

Approved by Justin. The calls are in [suggestions.md](suggestions.md).

## 2026-12-24: A sheet makes room for its message

A message on a bottom sheet takes its own space (above the footer button, or under the planting details) instead of drawing over the sheet. Rejected: drawing it just above the footer, which still covers the last button on sheets without a footer and on the details.

## 2026-12-24: Crop drawings

Approved by Justin in the [tech spec](../shipped/crop-drawings/tech-spec.md), with the [drawings](https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ). The variety picks the picture. The spelling guess allows one slip under 8 letters and two from 8 up; one in three drew pictures for words that aren't crops.

## 2026-12-22: Harvest logging

Approved by Justin. The calls are in [harvests.md](harvests.md).

## 2026-12-22: Harvest dates and reminders

Approved by Justin. The calls are in [reminders.md](reminders.md).

## 2026-12-21: Planting areas, after the phone check

Justin approved the revised [planting areas design](../shipped/planting-areas/design/Main.dc.html) ([canvas](https://claude.ai/artifact/U47AWkmAxq2MLTkK1iSaHN)) on 2026-12-21. It replaces the close-up and the parts of the 2026-12-18 entry that conflict with it.

- **One zoomable map, no close-up.** The garden map zooms from the whole garden to one foot across the screen. One finger pans, two fingers pinch. Zoomed out until a foot is under about 28 dp, a tap on a bed zooms to it. Tapping a bed's name zooms to the bed, and holding the name opens bed editing. Rejected: the close-up screen, which hid planting behind a step she had to discover.
- **The area comes before the form.** A tap on open ground drops a 1-foot planting with its four handles showing and a "New planting" tray (Cancel, Next). Next opens the form, and Cancel in the form goes back to the area. Rejected: drag to draw, because one finger now pans.
- **Moving lifts.** Tap a planting to select it, or hold it to pick it up. A lifted planting follows the finger over other plantings and into any bed, the map scrolls near the screen edge, and it drops only where it fits. Otherwise it slides back to a dashed outline of where it started. Resizing still stops at neighbors. Rejected: moves that needed a clear path.
- **The label beats the icon, on every planting** (Justin, 2026-12-21, 12-24). It shows whenever its text fits, giving up space above and below first. Icons fill what is left, up to 14 dp, and are left out under 10 dp; a second line waits for that room. Up to 8 plants never turn into dots. Nothing draws outside the planting. Labels run across: crop and variety on one line, else two, a long variety ends in "…", the crop is never cut. Rejected: vertical labels, labels fitted one planting at a time and dots for a few plants.
- **Plants and seed dots.** Plant cells stretch to fill the area, so plants spread to its ends. Seed dots sit at fixed spots in the bed at one density, so resizing never stretches them, and fewer show when zoomed out.
- **Crop list.** The crop field lists all her crops, scrolls (five and a half rows show), and filters on the start of any word.

## 2026-12-18: Planting areas

Superseded in part by the 2026-12-21 entry above.

Justin approved the [planting areas design](../shipped/planting-areas/design/Main.dc.html) ([canvas](https://claude.ai/artifact/U47AWkmAxq2MLTkK1iSaHN)) on 2026-12-18.

- **Plantings are drawn in a bed close-up.** Tapping a bed on the garden map opens that bed full screen. In the close-up, one finger draws, selects, moves and resizes. Two fingers pinch-zoom (up to one foot across the screen width) and pan. Rejected: drawing on the garden map, where one-finger drag already pans.
- **Drawing:** drag across open ground. The outline stops at neighbors and the bed edge, and the size shows while dragging. Edges snap flush to any edge within 3 in, on top of the hidden 1/8 in snap, so no slivers of bare soil are left between plantings. A quick tap adds a 1 ft spot. A planting is at least 2 in a side. Letting go opens the planting form.
- **Editing:** tap a planting to select it. Drag it to move it within the same bed, or drag one of its four edge handles to resize it. Every planting gets a tap target of at least 48 dp, and the nearest planting wins where targets overlap.
- **Look:** sown plantings get the crop's wash with a seed-dot texture. Planted ones get one circle of the crop's wash per plant. One plant scales up to fill its area, to a 72 dp maximum. Icons sit in a dot-free circle of the crop's wash. Planned plantings stay dashed.
- **Labels** appear whenever text fits: "Crop Variety" (crop in weight 500, variety in weight 400 Plum Gray), else the crop alone, else nothing. They sit on a dot-free strip of the crop's wash. Rejected: white pills and white icon circles (read as cartoonish and busy) and bold labels. Justin wants text, not icons alone, whenever it fits.
- **Form:** "Sown or planted" is a segmented control, with a plant count stepper when planted. The app remembers the choice for each crop, and the first time a crop is planted she has to choose. "From your seeds (optional)" allows one packet at most. Once a packet is picked, it shows alone with a clear button. Clearing it brings back the other packets and "+ New packet", which opens Add packet. Rejected: more than one packet per planting (too complex), and helper hints.
- Copy still needs a copywriter check: "From your seeds (optional)", "+ New packet", "Clear packet", "Drag it to move it within the bed, or drag an edge to resize it.", "Choose one. Next time it will be picked for you." and "Tap a planting to see it, move it or resize it." The voice.md Words table also needs its plant/sow row replaced with sown/planted.
