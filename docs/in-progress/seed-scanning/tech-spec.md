# Tech spec: Seed packet scanning

Status: Approved 2026-12-14 · Owner: Justin

## Summary

Scanning reads a packet's front and back with an in-app camera, recognizes the text on the phone with ML Kit, and turns it into a pre-filled Add packet form with a pure Kotlin parser. Nothing leaves the phone and no AI model runs. Packets gain four growing-info fields (schema v5), and plantings linked to a packet show an estimated ready date. It ships in three build PRs on a feature branch.

Inputs: [PRD](https://claude.ai/artifact/BVGBP9AQUzijfnS4b7edky), [approved design](https://claude.ai/artifact/G5MwWkunEsCpyXGsbqDB91), [architecture assessment](https://claude.ai/artifact/HinoXTNUSVSHtBYKV5AHEL), and the spike on branch `claude/project-thread-vr724u` (23 of Justin's packets, scored on his Pixel 9 Pro XL on 2026-12-14).

The spike's parser meets the 90% bar on crop, variety, source and plant spacing, but not yet on year (16 of 22), days to maturity (17 of 21), depth (19 of 23) or days to emerge (20 of 23). Those numbers are optimistic, since the parser was tuned on the same packets. The spec closes part of the gap with higher-resolution capture and a rotation retry; release is gated on crop, variety and source only (see Release bar).

## Pipeline

Everything runs on the phone, in the foreground, in about a second per packet on the Pixel.

1. **Capture** (`ui/scan`). CameraX `ImageCapture` in max-quality mode takes the front, then the back. Each photo stays in memory as a bitmap; a small copy feeds the retake thumbnails. Tapping a thumbnail retakes that side.
2. **Recognize** (`data/scan/PacketReader`). ML Kit Text Recognition v2 (bundled Latin model) reads each photo into lines with their bounding boxes and heights. If the back yields no year, it reads the back again turned 90° and 270°, since packets print stamps and side panels sideways.
3. **Parse** (`data/scan/PacketTextParser`). A pure function turns the front and back lines, plus the gardener's own crop and variety names, into a `ScannedPacket`: crop, variety, year, seed count, source, the four growing fields, and leftover notes (row spacing, sun). A field it can't read is null; it never guesses.
4. **Fill** (`PacketFormViewModel.applyScan`). The Add packet form takes every non-null field. In Edit packet's Scan to fill, it takes only fields that are blank. The form remembers which fields came from the scan for the Added tags and lists what it couldn't read.
5. **Discard.** The bitmaps and recognized text are dropped when the form opens. Only what the gardener saves is stored.

If the app is killed mid-scan, the photos are gone and the gardener lands back on the Seeds tab.

## Data model (schema v5)

`seed_packets` gains six nullable columns through `MIGRATION_4_5`, plain `ALTER TABLE ADD COLUMN` like v4. Existing packets get nulls.

| Column | Type | Rule | Why this shape |
| --- | --- | --- | --- |
| `daysToMaturityMin`, `daysToMaturityMax` | INTEGER | 1 to 365, min ≤ max, both or neither | The ready date needs numbers, and packets print ranges ("90-115 days"). A single value stores min = max |
| `daysToEmergeMin`, `daysToEmergeMax` | INTEGER | 1 to 365, min ≤ max, both or neither | Same shape as maturity, so both share one range type and form field |
| `plantingDepth` | TEXT | Up to 40 characters | Display only. Packets print "1/16 in", "1/4-1/2 in" |
| `spacing` | TEXT | Up to 40 characters | Display only. Packets print "4 in", "18-36 in", "2-3 seeds per mound" |

In the app these become `GrowingInfo(daysToMaturity: DayRange?, daysToEmerge: DayRange?, plantingDepth: String?, spacing: String?)` on `SeedPacket` and `PacketDraft`. `DayRange` is a small value class with its own parse and format ("60", "65-75"), checked with `require`. `SeedRepository` enforces the limits, as it does for year and seed count.

**Ready date.** A pure `ReadyDate.estimate(plantedDate, daysToMaturity)` returns a date or a date range. `GardenRepository` adds the linked packet's `GrowingInfo` to what the planting tray already loads, through the existing `seedPacketId`. Plantings store nothing new: edit the packet's days to maturity and every linked planting's estimate follows.

**Glossary additions** (`docs/code-style.md`): Scan, Growing info, Days to maturity, Days to emerge, Ready date.

## Reading and parsing

**Spike results** (parser alone, ML Kit text from Justin's Pixel, fields scored only on packets that print them):

| Field | Correct | Meets 90% | Main cause of misses |
| --- | --- | --- | --- |
| Source | 22 of 23 | Yes |  |
| Crop | 21 of 23 | Yes | Photo-style Baker Creek fronts |
| Variety | 20 of 22 | Yes | Same |
| Plant spacing | 20 of 22 | Yes |  |
| Days to emerge | 20 of 23 | No | Table cells read out of order |
| Depth | 19 of 23 | No | Small fractions misread (1" as 7") |
| Days to maturity | 17 of 21 | No | Two packets say it only in a sentence; table order |
| Year | 16 of 22 | No | Dot-matrix date stamps ML Kit never read |
| Seed count | 2 of 3 | n/a | Too few packets print it to score |

**What the build adds to close the gap**

- **Max-quality capture.** The spike used Justin's photos. The in-app camera takes the highest resolution the sensor offers and locks focus before capture, which helps small and dot-matrix print. Expected to help year and depth; measured in PR 2.
- **Rotation retry** on the back when no year is found (described in Pipeline). Costs under a second, only on misses.
- **Year sanity check.** A year outside 1900 to next year is dropped, not filled, so a misread never trips the form's year error.
- **A framing hint in the camera** (designed) to fill the frame with the packet.

The dot-matrix stamps may stay unreadable to ML Kit. If they do, year lands blank and the partial-read line names it. That's the honest failure: blank and visible, never wrong.

**Parser design.** The spike's `data/scan` code becomes production code after a cleanup to `docs/code-style.md`: `ScannedPacket` replaces the spike's `PacketDraft` (that name is taken by the repository's input), net weight is dropped, and row spacing and sun move into a leftover-notes string. It stays a pure Kotlin function with no Android types: `OcrLine` (text, box, height) is our own class, and `PacketReader` is the only code that touches ML Kit. Crop and variety prefer the gardener's own names (matched by `CropNames.key`), then the largest text on the front, then the back's title line. Source matches a bundled list of seed houses, front first, since the back can name a parent company.

**Dependencies.** `com.google.mlkit:text-recognition` (bundled, version as of the spike: 16.0.1) and CameraX (`camera-camera2`, `camera-lifecycle`, `camera-view`; latest stable at build time). The builder records the APK size change in the PR. No Play services download, no network permission.

## Screens and flows

The design canvas is the spec for layout and copy. This section covers how each piece is built.

**Camera** (`ui/scan`: `ScanRoute`, `ScanScreen`, `ScanViewModel`, `ScanUiState`). A full-screen overlay from the Seeds tab, shown by the app shell like the packet form (no navigation library). `ScanUiState` is a sealed interface: `NeedsPermission`, `Front`, `Back(front)`, `Reading(front, back)`, `Done(scanned)`. The CameraX preview is the only part not under test; everything around it takes state and callbacks, with previews that use a still image.

**Camera permission.** `CAMERA` in the manifest with `uses-feature android.hardware.camera required="false"`, so phones without a camera can still install the app; the Scan entry hides on them. Asked once, on the first scan. If the gardener declines, the camera screen explains and offers "Type it in". The design has no screen for a declined permission yet: the designer adds it during PR 2 review.

**Form pre-fill.** `PacketFormViewModel.applyScan(scanned, onlyBlank)` fills fields and records them in `PacketFormUiState.scannedFields` for the Added tags (Scan to fill) and the partial-read line, which names the fields the scan couldn't read. A form untouched since the scan closes without the discard prompt, as designed; any edit brings the prompt back. "Scan again" reopens the camera and replaces scanned values only in fields the gardener hasn't edited.

**Duplicate hint.** `SeedRepository.observeMatchingPackets(cropName, variety)` matches by `CropNames.key` on both and returns packets newest year first. The form shows nothing for zero, the year and an open-it tap target for one, and the count with a list sheet for two or more. It updates as the gardener edits crop or variety, so a corrected variety re-checks. Edit packet excludes the packet being edited.

**Save and scan another** saves and reopens the camera on the front, like Save and add another. **Scan to fill** on Edit packet opens the same camera and calls `applyScan(onlyBlank = true)`. Both reuse the form and camera code, so Scan to fill stays in scope: about 100 lines, not the cost the PRD set as the bar for cutting it.

**Growing info, typed by hand.** The form gets a growing-info section (days to maturity, days to sprout, planting depth, spacing) for every packet, scanned or not. Day fields accept "60" or "65-75" and show an error for anything else. The packet sheet shows the filled fields.

**Planting tray.** A planting linked to a packet with days to maturity shows the ready-date card from the design: a date or a range with "in N days", the past-date wording, and the "if planted" wording for planned plantings. Display only. No reminders.

**Changes to shipped Seeds screens** (design, 2026-12-14): the packet sheet shows the amount as a read-only pill, first in its facts row, with no picker; Seeds list rows and the packet sheet show the year only, dropping "N years old". The `PacketAge` helper loses its age text and its tests change with it.

## Test plan

| Area | Kind | Covers |
| --- | --- | --- |
| Migration 4 to 5 | Robolectric | Columns added, existing packets keep their data with nulls in the new columns |
| `SeedRepository` | Robolectric, in-memory DB | Growing-info limits (range order, 1 to 365, text length), matching packets by key, newest first, edited packet excluded |
| `DayRange`, `ReadyDate` | JVM | "60", "65-75", rejects "75-65" and "0"; single date and range; planned and past plantings; a missing packet or blank maturity gives no estimate |
| `PacketTextParser` | JVM, fixtures | Each spike packet's recognized text, committed as JSON under `app/src/test/resources/scan/` (packet text only, no photos). Per-field expectations from `truth.csv` |
| Accuracy floor | JVM, fixtures | Scores every field over all fixtures and fails if any field drops below its count at the PR's merge. A parser change can't quietly make another field worse |
| Empty and failed reads | JVM + VM | Nothing readable gives an empty draft and a partial-read line naming every field; first scan with an empty crop catalog; a year out of range is dropped |
| `PacketFormViewModel` | Robolectric | `applyScan` fills all vs only blank; Scan again keeps the gardener's edits; untouched scanned form closes without the discard prompt; Save and scan another |
| `ScanViewModel` | Robolectric | Front, back, retake either side, permission declined, reading failure lands on the form with everything blank |
| Screens | Compose UI | Form with Added tags and the partial-read line, the duplicate hint for one and for two or more, ready-date card in each wording, amount pill |
| On the phone | `verify-on-phone` | Five of Justin's packets end to end on the Pixel, including one worn packet and one Baker Creek, plus a permission decline |

The fixtures are the spike packets, so the floor guards against regressions but can't prove accuracy on new packets. The real check is Justin's manual testing on other brands (see Release bar).

## Build PRs

A docs PR opens the feature branch first (PRD, this spec, design source under `docs/in-progress/seed-scanning/`, the design decisions entry, and the PRD's backlog items in `docs/backlog.md`). Then three build PRs, each about 1,500 lines with tests, each branching from and merging back into the feature branch. Each ends with one design review from the builder's screenshots.

| PR | Contents | Usable on its own |
| --- | --- | --- |
| 1. Growing info and shipped-screen changes | Schema v5, migration and test, `DayRange`, `GrowingInfo`, repository limits, `ReadyDate`; growing-info section in the packet form, packet sheet display, planting-tray ready-date card; amount pill and year-only display; glossary | Yes: gardeners can type growing info and see ready dates |
| 2. Scanning | ML Kit and CameraX dependencies, camera permission, `ui/scan` camera flow, `PacketReader` with rotation retry, `PacketTextParser` from the spike cleaned up, fixtures and accuracy floor, `applyScan` with the partial-read line, Scan entries on the Seeds tab (pill and empty state). Re-scores the spike packets with in-app captures and posts the table in the PR | Yes: scan a new packet into the form |
| 3. Scanning extras | Duplicate hint (one and two or more), Save and scan another, Scan to fill on Edit packet with Added tags, declined-permission screen | Completes the PRD |

Then the feature PR to `main`, after the docs move to `docs/shipped/`, with Justin's OK. PR 1 can start as soon as the spec is approved; nothing in it depends on accuracy.

## Engineering decisions

These go into `docs/decisions/seeds.md` with the build PRs.

| Decision | Rejected alternative | Why |
| --- | --- | --- |
| CameraX in-app camera | ML Kit Document Scanner | The scanner is Google's own full-screen UI, needs a Play services module download, and can't run the designed front-then-back flow |
| Still photos at max quality | Live frame analysis | Packets don't move; stills give more resolution for small print and are easier to test |
| Parser only, no AI model | Gemini Nano filling blanks | Justin's call, 2026-12-14. Nano moved only days to emerge past 90%, cost about 10 seconds a packet and ran only on newer phones |
| Days as min and max integers | One text field | The ready date needs numbers, and packets print ranges |
| Depth and spacing as text | Normalized inches | Display only, and packets mix units and phrasing ("2-3 seeds per mound") |
| Ready date computed when shown | Stored on the planting | Editing the packet's maturity updates every linked planting |
| Photos and recognized text never stored | Keep them for re-parsing later | Privacy and storage; a better parser can't help packets already entered without photos, and the gardener can rescan |
| Rotation retry only when the year is missing | Always read all rotations | Keeps the common case near one second |

## Release bar

Crop, variety and source must reach 90% (Justin, 2026-12-14); the spike already has them there. Days to maturity at 90% is a stretch goal. Year, seed count, days to emerge, depth and spacing are benchmarked, not gating.

PR 2 posts the full per-field table from in-app captures of the spike packets. Justin then tests the build on packets from other brands; the builder scores those against what he enters and adds them to the fixtures, so the accuracy floor grows with each new packet. Release needs the three essentials at 90% on those new packets too, not only on the spike set.
