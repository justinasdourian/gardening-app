# Gardening app backlog

Ideas that are out of scope for now. Nothing here is committed. Roughly ordered by the current roadmap; reorder as priorities change. Justin edits the [backlog doc](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd); this copy is synced from it in each docs PR.

## Ideas

- **Yield tracking.** Record what each planting produced.
- **Crop rotation.** History of what grew in each square, and suggestions for what to plant next.
- **Interplanting.** More than one crop in the same part of a bed, such as radishes between carrots or lettuce under tomatoes, with planting areas that overlap. Important for the future. Planting areas launch without overlap (decided 2026-12-16).
- **Household sharing.** Several phones editing the same garden, which needs sync and probably accounts. Not now (decided 2026-12-04): one phone holds the garden.
- **iOS.** Spec approved 2026-12-24. The build starts after the harvest basket.
- **Cloud database and sync.** A hosted database (e.g. Supabase) instead of phone-only storage. Needed for household sharing. V1 uses Android Auto Backup instead (decided 2026-12-04).
- **Succession planning.** Plan the next crop for part of a bed while the current one is still in the ground. Important for the planning theme. Planting areas keep the rule that a planned crop needs empty space (decided 2026-12-16).
- **Describe a planting in words.** Type or say something like “two rows of Nantes carrots, sown thick, left side” and have Gemini Nano fill in the planting for review. Next step on top of planting areas, whose data model and form leave room for it (decided 2026-12-18).
- **Rotated plantings.** Turn a planting to an angle inside its bed. Planting areas stay square to the bed’s sides and turn only with the bed (decided 2026-12-18).
- **Crop detail card.** Tap a square to bring up a card with details about the crop. V1 shows only crop, variety, count and dates, and squares show just the crop's first letter.
- **Transplant.** Move a planting to another square or bed and keep its history. For now, clear and replant.
- **Restore archived beds.** Bring back a removed bed that had history. The multi-bed release archives but can't restore.
- **Multiple yards.** More than one yard per app, such as a community plot. The multi-bed release has one yard.
- **Sun and shade.** A future epic: north marker on the yard map, sun path, and shade, so the user can plan what grows where.
- **Location and seasonal info.** Use the phone’s location to set the zone and bring in local weather, sunrise and sunset, and sun direction. Online crop suggestions launch with a zone picked in settings and no location permission (decided 2026-12-21).
- **Yard features.** A fixed yard size plus landmarks on the map: property lines, the house, shade trees.
- **Bulk clear.** Clear every planting in a bed at once. Deliberately left out of multi-bed because harvest will carry its own data (yield, notes). Revisit if users ask.
- **Square-level TalkBack.** Screen-reader access to individual squares on the yard map. The multi-bed release makes beds readable but not squares (decided 2026-12-05: not an expected use case for current users).
- **Plantings bigger than one square.** One planting that spans several squares (a squash across a 2x2), and grouping same-day plantings into one History row. Planting history keeps one row per square for now (decided 2026-12-06).
- **Bed history.** Look back at everything a bed has held, including archived beds. Planting history is about the plant, not the bed (decided 2026-12-06).
- **Backfill past plantings.** Log plantings from before the app. Not in the planting history release (decided 2026-12-06).
- **Edit past plantings.** Fix a cleared planting's crop, variety or dates, or delete one entered by mistake. The planting history release only lets notes change after clearing.
- **Fancier icons for heirloom plants.** Heirloom plant types get a fancier animation or icon in the garden. A fun nice-to-have that shows the app’s personality (added 2026-12-11).
- **Merge duplicate crops.** Combine two crops or varieties that mean the same thing, such as "Tomatoe" and "Tomato". Seed inventory only renames, and blocks renaming onto an existing name (decided 2026-12-12).
- **Seed shelf-life warnings.** Flag packets likely past their prime, by crop. Seed inventory shows age from the year only (decided 2026-12-12).
- **Built-in crop and variety list.** Suggest common crops and varieties the user hasn't entered yet. Seed inventory suggests only from the user's own seeds and plantings (decided 2026-12-12).
- **Compare a scanned packet with the ones you have.** An on-device model highlights what differs (variety, year, USDA zone), building on seed packet scanning's "Do I have this already?" hint (decided 2026-12-14).
- **Barcode scanning and a shared packet database.** No public database knows seed packets; a shared one needs a backend (decided 2026-12-14).
- **Cloud reading for scans.** Send packet text to a hosted model for better accuracy. Seed packet scanning stays on the phone (decided 2026-12-14).
- **Keep packet photos.** Seed packet scanning discards photos once the form opens (decided 2026-12-14).
- **Update a packet's amount from a scan.** Rescan a packet to mark how much is left (decided 2026-12-14).
- **Scan accuracy across more brands.** The first test set was mostly Botanical Interests; add packets from other brands and tune the reader (decided 2026-12-14).
- **Gemini Nano for scans on newer phones.** May read variety names better than text matching, but cost about 10 seconds a packet in the spike and runs only on recent flagships (decided 2026-12-14).
- **Capture more of a packet's back.** Scanning saves only row spacing and sun to Notes, so a packet with much more growing info (such as Royal Chantenay carrot) shows just "Full sun". Save more of what the back says (added 2026-12-14).
- **Ask about notifications again after a long break.** Android can switch off notifications for an app that goes unused for a few months, such as over winter. If they were on before, ask once more when she next opens To do (decided 2026-12-22).
- **Amounts from harvest descriptions.** Read counts or weights out of what she writes about a harvest, with an LLM. Harvest logging launches with free text only, so we can see how people write them first (decided 2026-12-22).
- **"Date to clear" reminder.** A reminder she sets to clear a planting and make room for what goes in next. Waits for USDA zone support, like any nudge to clear (decided 2026-12-22).
- **Planted date looks like an error.** User feedback on the planted crop card: a red pill of “planted X days ago” looks like I did something wrong.
- **Draw the crops people add.** Once the app is online, keep track of the crops users add that have no drawing, and draw them. Until then they show a letter (added 2026-12-24).
- **Move a garden between Android and iPhone.** Take beds, plantings, seeds and history along when switching phones. The first iPhone version starts with an empty garden (decided 2026-12-24).
- **Starting seeds indoors.** Its own release: record seedlings started indoors, with their thinning, fertilizing and move-outside timing. Online crop timing launches with sown and planted crops only (decided 2026-12-28).
