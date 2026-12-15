# Seed inventory data decisions

Seed packets, names, renames and the packet form. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-14: Camera feedback after the phone check

**The picture counts as taken when the sensor starts on it.** The shutter buzzes and says to hold still; CameraX’s capture-started callback then blinks the preview and shows the frame on screen as the thumbnail, until the photo arrives. Rejected: blinking on the tap, before focus and exposure, which would tell the gardener to move the packet too early.

**Depth and spacing are tidied where they are shown.** “1/4in” reads as “¼ in” on the packet sheet and planting tray; the stored text and the form keep what was typed or scanned. Rejected: rewriting on save, which would change what the gardener typed.

## 2026-12-14: Duplicate hint and Scan to fill

Implements PR 3 of the [seed scanning spec](../in-progress/seed-scanning/tech-spec.md).

**The hint shows on every packet form.** Typed, scanned and Edit, following crop and variety as they change, and leaving out the packet being edited. Rejected: only after a scan, which would hide it from a gardener typing a duplicate.

**A packet opened from the hint is read-only.** Edit, Delete and planting links would leave the unsaved form and lose it. Rejected: asking to discard the form first, which gets in the way of a quick look.

**Save and scan another opens a fresh form.** Unlike Save and add another, no year or source carries over, so a field the next scan can't read stays blank.

## 2026-12-14: Scanning a packet

Implements PR 2 of the [seed scanning spec](../in-progress/seed-scanning/tech-spec.md), which records the camera, parser-only and capture choices.

**Text and thumbnails live in memory while the form is open.** Full photos are dropped as soon as they are read. The designed form shows both photos and retakes one side, so `ScanViewModel` keeps each side's recognized text and a small copy until the form closes; nothing is written to disk. Rejected: dropping everything when the form opens, which would make a retake redo both sides.

**Network permissions are removed from the manifest.** ML Kit's usage reporting adds them; the app sends nothing.

**The release APK ships arm64 and 32-bit ARM only.** ML Kit's reader is about 11 MB per processor type. The release APK grows from 11 MB to 35 MB; with x86 and x86_64 it would be about 60 MB. Debug builds keep every type for the emulator.

**A rotated re-read supplies only the year.** Its boxes are in the turned photo's frame, so mixing its lines into the layout matching could move other fields. Rejected: parsing all rotations together.

**A read with nothing in it shows "Couldn't read this packet".** A recognizer failure is treated the same way, since the gardener's remedy is the same. Rejected (from the spec's test plan): opening the blank form, which the design replaced with that sheet.

**Row spacing and sun go to Notes in the parser's words.** They quote the packet. Rejected: stored fields.

## 2026-12-14: Growing info and ready dates

Implements PR 1 of the [seed scanning spec](../in-progress/seed-scanning/tech-spec.md).

**Days are a low and a high integer.** The ready date needs numbers and packets print ranges; a single number stores both the same. Rejected: one text field.

**Depth and spacing are text.** They are only shown, and packets mix units and phrasing. Rejected: normalized inches.

**The ready date is computed when shown.** Editing a packet's days to maturity updates every linked planting. Rejected: storing it on the planting.

**The yard state carries the packets.** `YardViewModel` reads `SeedRepository.observePackets` and the tray looks up the planting's packet by id, so edits reach an open sheet. Rejected: joining packets into `GardenRepository`'s planting query, which would put packet fields on `Planting` everywhere it is used.

## 2026-12-12: Planting from seeds

Implements PR 5 of the [seed inventory spec](../shipped/seed-inventory/tech-spec.md).

**The pick follows the crop and variety.** `PlantingForm` holds the crop's offered packets and the picked id. Editing the crop or variety drops the pick once either stops matching its packet, so a planting never links a packet it no longer names. Picking fills the variety; tapping the pick again unpicks it and keeps the variety. Editing a planting also offers the packet it is already linked to, even once used up, so the link can be seen and removed.

**"How much is left?" is claimed when shown.** After a new planting saves with a packet and a date of today or earlier, `claimAmountPrompt` records the day and the sheet opens. A skip or swipe-away counts as asked, so planting eight carrot squares asks once. Planned plantings and edits never ask. Rejected: asking again until answered, which nags during a sowing session.

**The crop dropdown is a popup.** Crops used before appear in a non-focusable popup under the field while it has focus, each with its packets on hand, so tapping a row never drops the keyboard. The packet form keeps chips, where a packet count means little.

**Orphan crops don't block renames.** A crop nothing uses lingers when a planting is edited to a new crop name. The rename list shows only crops in use, and renaming onto an orphan's name deletes the orphan first. Renaming onto a crop something uses is still blocked.

## 2026-12-12: Crop sheet and renaming from History details

Implements PR 4c of the [seed inventory spec](../shipped/seed-inventory/tech-spec.md).

**One flow feeds the crop sheet and History details.** `CropRepository.observeCropDetails` returns a crop with its named varieties and what uses them, so the Seeds crop sheet and History details agree on which crops and varieties have packets. Counts include used-up packets and cleared or canceled plantings, the same scope a rename rewrites, so "Changes it on 2 packets and 3 plantings" is the whole truth. Rejected: counting only plantings in the ground, which would hide rows a rename still touches.

**A variety opens something, in this order.** Its newest packet (newest year first, no year last), else its newest planting that isn't canceled, in History details. A variety whose only plantings were canceled has nothing History can show, so its row isn't tappable; it's renamed by editing a packet or planting it again.

**Rename is where the data is.** A crop or variety that has packets is renamed from the Seeds tab. History details offers a pencil only for a crop or variety with no packets, so there is one way to rename each thing. Taken names are refused as you type, from the live list of crop or variety names, and the view models ignore the exception if a rename races another change.

**The Seeds row in History details opens the packet sheet over the planting.** The sheet is the same one the Seeds tab uses, so back returns to the details being read. Its planting rows open that planting, and its Edit button hands off to the Seeds tab, which opens the Edit form (`requestedEditId` through the shell), because the form lives there. Rejected: switching to the Seeds tab for the sheet, where back landed on Garden.

## 2026-12-12: Editing a packet's variety

Implements PR 4b of the [seed inventory spec](../shipped/seed-inventory/tech-spec.md).

**The form decides the scope, the repository enforces it.** `PacketFormViewModel` asks "Rename X everywhere, or just this packet?" only when the crop is unchanged, other packets or plantings use the old variety, and the new name isn't a variety the crop already has (that just moves this packet). A change of spelling alone (same `CropNames.key`) calls `updatePacket(renameVarietyEverywhere = true)` without asking, because a "just this packet" save would snap back to the spelling other rows already use. Rejected: always asking, which nags for a typo fix.

**The crop field locks on planted-from, the repository decides the rest.** The form shows the crop read-only when plantings in the ground link the packet, the same list the packet sheet shows. A packet linked only by a planned planting is also locked in the repository; the form learns that from `PacketCropLockedException`, restores the crop and shows the locked copy. Rejected: a new "any link" field on `SeedPacket` just to lock one case up front.

## 2026-12-12: Names, renames and variety spelling

Implements PR 2 of the [seed inventory spec](../shipped/seed-inventory/tech-spec.md).

**Names compare by key.** Type-ahead draws on plantings and packets, deduplicated by `CropNames.key`; varieties are filtered in Kotlin because SQLite folds only ASCII case. A variety saves as the crop first spelled it, so "sungold" becomes "Sungold"; fixing a spelling is a rename. Alternative: keep what was typed, rejected because type-ahead would list near-duplicates.

**Renames can't merge.** Renaming onto a different existing crop or variety is blocked (merging is backlog); a case-only change is allowed. A variety rename also rewrites cleared and canceled plantings, for its crop only.

## 2026-12-12: Seed packets data layer (schema v4)

Implements PR 1 of the [seed inventory spec](../shipped/seed-inventory/tech-spec.md).

**Migration by ALTER.** `seed_packets` is created and `plantings` gains a nullable `seedPacketId` foreign key with `ALTER TABLE ADD COLUMN`; Room accepts it, so no rebuild. The migration test proves it and that the key is enforced.

**Amount is stored as text.** `SeedAmount.stored` ("FULL", "SOME", "LOW", "EMPTY") is what the converter writes, so reordering the enum can't change data.

**Limits live in `SeedRepository`, not the entity.** Year runs 1900 to next year, which needs a clock (injected, so tests can fix it). Seed count, source and notes are checked there too.

**The crop is locked by any link.** A packet's crop can't change while any planting links to it, planned or canceled included, because a link must always match the crop. Deleting is blocked only by plantings in the ground, as History counts them; the rest are unlinked. `deletePacket` takes `today` for that rule.

**`CropRepository` owns the crop catalog.** `GardenRepository` exposes it as `crops` and `SeedRepository` shares it, so crop rules live once.

