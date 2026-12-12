# Gardening app backlog

Ideas that are out of scope for now. Nothing here is committed. Roughly ordered by the current roadmap; reorder as priorities change. Justin edits the [backlog doc](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd); this copy is synced from it in each docs PR.

## Ideas

- **Expected harvest dates and reminders.** Days-to-harvest per crop, plus a heads-up when a square is ready.
- **Seed inventory.** What seeds you have, how many, and how old.
- **Multiple beds.** More than one bed, and beds of sizes other than 4x8.
- **Yield tracking.** Record what each planting produced.
- **Crop rotation.** History of what grew in each square, and suggestions for what to plant next.
- **Interplanting.** More than one crop type per square. V1 allows one.
- **Household sharing.** Several phones editing the same garden, which needs sync and probably accounts. Not now (decided 2026-12-04): one phone holds the garden.
- **iOS.** Not planned. Everyone using the app is on Android.
- **Cloud database and sync.** A hosted database (e.g. Supabase) instead of phone-only storage. Needed for household sharing. V1 uses Android Auto Backup instead (decided 2026-12-04).
- **Succession planning.** Plan the next crop for a square while the current one is still in the ground. V1's future-date approach can't do this.
- **Crop detail card.** Tap a square to bring up a card with details about the crop. V1 shows only crop, variety, count and dates, and squares show just the crop's first letter.
- **Transplant.** Move a planting to another square or bed and keep its history. For now, clear and replant.
- **Restore archived beds.** Bring back a removed bed that had history. The multi-bed release archives but can't restore.
- **Multiple yards.** More than one yard per app, such as a community plot. The multi-bed release has one yard.
- **Sun and shade.** A future epic: north marker on the yard map, sun path, and shade, so the user can plan what grows where.
- **Yard features.** A fixed yard size plus landmarks on the map: property lines, the house, shade trees.
- **Bulk clear.** Clear every planting in a bed at once. Deliberately left out of multi-bed because harvest will carry its own data (yield, notes). Revisit if users ask.
- **Square-level TalkBack.** Screen-reader access to individual squares on the yard map. The multi-bed release makes beds readable but not squares (decided 2026-12-05: not an expected use case for current users).
- **Plantings bigger than one square.** One planting that spans several squares (a squash across a 2x2), and grouping same-day plantings into one History row. Planting history keeps one row per square for now (decided 2026-12-06).
- **Bed history.** Look back at everything a bed has held, including archived beds. Planting history is about the plant, not the bed (decided 2026-12-06).
- **Backfill past plantings.** Log plantings from before the app. Not in the planting history release (decided 2026-12-06).
- **Edit past plantings.** Fix a cleared planting's crop, variety or dates, or delete one entered by mistake. The planting history release only lets notes change after clearing.
- **Fancier icons for heirloom plants.** Heirloom plant types get a fancier animation or icon in the garden. A fun nice-to-have that shows the app's personality (added 2026-12-11).
- **Merge duplicate crops.** Combine two crops or varieties that mean the same thing, such as "Tomatoe" and "Tomato". Seed inventory only renames, and blocks renaming onto an existing name (decided 2026-12-12).
- **Seed shelf-life warnings.** Flag packets likely past their prime, by crop. Seed inventory shows age from the year only (decided 2026-12-12).
- **Built-in crop and variety list.** Suggest common crops and varieties the user hasn't entered yet. Seed inventory suggests only from the user's own seeds and plantings (decided 2026-12-12).
