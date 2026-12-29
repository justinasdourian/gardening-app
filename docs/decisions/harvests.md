# Harvest decisions

Logging harvests, clearing and undoing a clear. Newest first. Other areas: [decisions index](README.md).

## 2026-12-24: The harvest animation

From the [tech spec](../shipped/harvest-basket/tech-spec.md); Justin approved the [PRD](../shipped/harvest-basket/prd.md) and design.

- **What plays comes from the harvest count and one saved seed**, so it can't disagree with the log after an undo, a delete or a restored backup. Rejected: a basket column on each harvest, or a saved basket start.
- **The number of pops after a basket is drawn once per basket**, `1 + nextInt(10) + nextInt(11)` from one `java.util.Random(seed)`, so undoing and logging again plays the same. Rejected: Kotlin's `Random`, whose numbers may change between versions.
- **Crops are drawn once into bitmaps and only the bitmaps move.** Rejected: drawing paths each frame, over 1,300 layers for a basket of lantana.
- **The layer sits inside each surface**, the map, the details sheet and To do, since a sheet opens in its own window. Each surface keeps its own message position for the basket to rest on.
- **Motion is ported to Kotlin**, checked against positions exported from the prototype. Rejected: a Lottie or video file, which can't show her own crops.

## 2026-12-23: A logged harvest replaces the Start harvest day as the clear limit

Justin: once a harvest is logged before the day she tapped Start harvest, only her last logged harvest limits the clear date, so an accidental tap can't block the right day. "Clear planting" therefore no longer hides for days before Start harvest. This narrows the entry below, which still holds when nothing is logged. Rejected: keeping both limits, where the only way out was to delete the harvest, correct the start and log it again.

## 2026-12-23: No clearing before Start harvest

Justin: a planting can't come out on a day before she tapped Start harvest. The clear calendar starts there, or at her last logged harvest if that is later, and the log sheet's "Clear planting" switch hides for earlier days. Rejected: allowing it and hiding the negative length. Lengths of zero or less stay hidden, since saved data may already have such dates.

## 2026-12-22: Harvest logging data

From the [tech spec](../shipped/harvest-logging/tech-spec.md).

- **The harvest start is worked out** as the earlier of her first logged harvest and her own Start harvest day, which stays in `plantings.harvestStartedDate`. Rejected: storing the combined date, because two copies can drift and Undo would have to restore both.
- **A `harvests` table**, one row per picking. Rejected: a dated list in notes or a JSON column, because edits, dates and later parsing need rows.
- **A deleted harvest's row is deleted**, not flagged. Nothing else refers to it, and Undo holds it.
- **Clearing, canceling and restoring live in one internal class**, `PlantingClearing`. Rejected: growing `GardenRepository`, since log-and-clear needs the same code in its transaction.
- **Undo has its own `UndoRepository`**, since it now spans plantings, harvests and reminders. `GardenRepository` and `ReminderRepository` each expose it as `undos`, which keeps their callers' constructors as they were.

## 2026-12-22: Harvest logging design

Justin approved the [harvest logging design](../shipped/harvest-logging/design/Main.dc.html) ([canvas](https://claude.ai/artifact/8oV8YKVdFy8ekbBiSviqXE)) on 2026-12-22.

- **A small basket marks a planting she's harvesting**, on the map, in the tray and in History. It sits at the end of the label's first line, or in a corner when the crop name needs the room. Rejected: a dot, which reads as a notification, and a green outline.
- **One harvest button in the tray, Log harvest.** The first harvest she logs starts the harvest. It is the main button once she's harvesting or within 7 days of the harvest date, and a quiet text button before that. Start harvest leaves the tray but stays in To do, notifications and the Harvest reminder, for gardeners who never log.
- **One "Clear planting" switch in the log sheet**, off by default and the same for every crop. Rejected: guessing which crops are picked once (carrots come up over weeks), a second tray button, and a question after saving.
- **One date field, showing today.** Rejected: Today, Yesterday and Another day buttons, which were more than the choice needs.
- **Details shows the latest 3 harvests, then Show all.** History shows them all. Nothing prompts her to fill in harvests she didn't log.
- **"Harvesting since" is the earlier of her first logged harvest and the day she tapped Start harvest.** Deleting her only harvest returns the planting to growing, unless she started the harvest herself.
- **Every clear gets Undo**, and a cleared planting's History page offers "Undo clear" while the ground is free. Rejected name: "Put back in garden", which on last year's garlic reads like planting it again.
- **A banner is one short sentence** that says what happened, with no tips, next steps or where to find things. Banners shipped before this rule are shortened in the first build PR. See [voice.md](../voice.md).
