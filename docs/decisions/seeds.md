# Seed inventory data decisions

Seed packets, names, renames and the packet form. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-12: Editing a packet's variety

Implements PR 4b of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**The form decides the scope, the repository enforces it.** `PacketFormViewModel` asks "Rename X everywhere, or just this packet?" only when the crop is unchanged, other packets or plantings use the old variety, and the new name isn't a variety the crop already has (that just moves this packet). A change of spelling alone (same `CropNames.key`) calls `updatePacket(renameVarietyEverywhere = true)` without asking, because a "just this packet" save would snap back to the spelling other rows already use. Rejected: always asking, which nags for a typo fix.

**The crop field locks on planted-from, the repository decides the rest.** The form shows the crop read-only when plantings in the ground link the packet, the same list the packet sheet shows. A packet linked only by a planned planting is also locked in the repository; the form learns that from `PacketCropLockedException`, restores the crop and shows the locked copy. Rejected: a new "any link" field on `SeedPacket` just to lock one case up front.

## 2026-12-12: Names, renames and variety spelling

Implements PR 2 of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**Names compare by key.** Type-ahead draws on plantings and packets, deduplicated by `CropNames.key`; varieties are filtered in Kotlin because SQLite folds only ASCII case. A variety saves as the crop first spelled it, so "sungold" becomes "Sungold"; fixing a spelling is a rename. Alternative: keep what was typed, rejected because type-ahead would list near-duplicates.

**Renames can't merge.** Renaming onto a different existing crop or variety is blocked (merging is backlog); a case-only change is allowed. A variety rename also rewrites cleared and canceled plantings, for its crop only.

## 2026-12-12: Seed packets data layer (schema v4)

Implements PR 1 of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**Migration by ALTER.** `seed_packets` is created and `plantings` gains a nullable `seedPacketId` foreign key with `ALTER TABLE ADD COLUMN`; Room accepts it, so no rebuild. The migration test proves it and that the key is enforced.

**Amount is stored as text.** `SeedAmount.stored` ("FULL", "SOME", "LOW", "EMPTY") is what the converter writes, so reordering the enum can't change data.

**Limits live in `SeedRepository`, not the entity.** Year runs 1900 to next year, which needs a clock (injected, so tests can fix it). Seed count, source and notes are checked there too.

**The crop is locked by any link.** A packet's crop can't change while any planting links to it, planned or canceled included, because a link must always match the crop. Deleting is blocked only by plantings in the ground, as History counts them; the rest are unlinked. `deletePacket` takes `today` for that rule.

**`CropRepository` owns the crop catalog.** `GardenRepository` exposes it as `crops` and `SeedRepository` shares it, so crop rules live once.

